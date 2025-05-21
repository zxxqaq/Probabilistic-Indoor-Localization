package com.sps.locationandaction2;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.res.AssetManager;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.RequiresPermission;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

interface OnSelectCellReadyListener {
    void onSelectCellReady(String selectCell);
}

public class MainActivity extends AppCompatActivity implements OnSelectCellReadyListener {
    //    The wifi manager.
    private WifiManager wifiManager;
    Button gather, logTables, export, scanIteration, scanFull;
    Spinner cellSelector;
    ImageView stickMan, mapImage;
    private final Map<String, Map<String, int[]>> bssidTables = new HashMap<>();
    private boolean gatheringRss = false;
    private String currentRssLabel = "";
    private final Bayes bayes = new Bayes();
    private Map<String, Float> priorMap = bayes.priorMap();
    private Map<String, Map<String, Map<Integer, Float>>> pmf = new HashMap<>();
    private Map<String, Integer> scanResultMap = new HashMap<>();
    private final List<String> testResults = new ArrayList<>();
    private stickManPosition positioner = new stickManPosition();
    private String cellOption = "";

    public class WifiReceiver extends BroadcastReceiver {

        private OnSelectCellReadyListener listener;

        public void setOnSelectCellReadyListener(OnSelectCellReadyListener listener) {
            this.listener = listener;
        }

        @RequiresPermission(allOf = {
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_WIFI_STATE,
                Manifest.permission.CHANGE_WIFI_STATE,
                Manifest.permission.ACCESS_COARSE_LOCATION})
        @Override
        public void onReceive(Context context, Intent intent) {
            List<ScanResult> results = wifiManager.getScanResults();
            saveRssFeature(results);
            gatheringRss = false;
            unregisterReceiver(this);
            Log.d("Gathering", "Gathering done");

            if (Objects.equals(currentRssLabel, "start")) {
                Log.d("Bayes", "start bayes");
                String selectCell = bayes.selectCell(pmf, scanResultMap, priorMap);
                if (selectCell.equals("none")) {
                    // Manually retry
                    Log.d("Bayes", "Cell votes equal, pls retry"); // TODO: change this to Toast
                }else {
                    Log.d("Bayes", "Predicted cell: " + selectCell);
                    saveTestResult(selectCell);
                    if (listener != null) {
                        listener.onSelectCellReady(selectCell);
                    }
                }

            }
        }
    }
    private WifiReceiver wifiReceiver = new WifiReceiver();
    @Override
    public void onSelectCellReady(String selectCell) {
        // 这里执行UI更新代码，比如
        positioner.placeStickMan(selectCell, stickMan, mapImage);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        setContentView(R.layout.activity_main);
        EdgeToEdge.enable(this);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        try {
            Set<String> boostedBssids = Bayes.loadBoostedBssids(this);
            bayes.setBoostedBssids(boostedBssids);

            loadOuiDatabase(getAssets().open("oui.txt"));
            copyAllAssetsToLocal();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        wifiReceiver.setOnSelectCellReadyListener(this);

        cellSelector = findViewById(R.id.cellSelector);
        stickMan = findViewById(R.id.stickManIcon);
        mapImage = findViewById(R.id.mapImage);
        gather = findViewById(R.id.gatherDataBtn);
        logTables = findViewById(R.id.logTablesBtn);
        export = findViewById(R.id.exportDataBtn);
        scanIteration = findViewById(R.id.scanBtnIteration);
        scanFull = findViewById(R.id.scanBtnFullRun);

        pmf = PMFLoader.loadAllPMFs(this);

        // ask for permission to access the location (wifi scan)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 1);
        }

        // Set the wifi manager
        wifiManager = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);

        cellSelector.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                cellOption = parent.getItemAtPosition(position).toString();
                positioner.placeStickMan(cellOption, stickMan, mapImage);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                stickMan.setVisibility(View.INVISIBLE);
            }
        });

        gather.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cellOption = cellSelector.getSelectedItem().toString();
                startRssGathering(cellOption);
            }
        });

        logTables.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Log.d("HistogramInit", "Logging histogram tables in memory");
                if (bssidTables.isEmpty()) {
                    Log.w("HistogramInit", "bssidTables is empty!");
                    return;
                }
                for (Map.Entry<String, Map<String, int[]>> bssidEntry : bssidTables.entrySet()) {
                    String bssid = bssidEntry.getKey();
                    Log.d("HistogramInit", "BSSID: " + bssid);
                    for (Map.Entry<String, int[]> cellEntry : bssidEntry.getValue().entrySet()) {
                        String cell = cellEntry.getKey();
                        int[] hist = cellEntry.getValue();

                        StringBuilder sb = new StringBuilder(cell);
                        for (int count : hist) {
                            sb.append(" ").append(count);
                        }
                        Log.d("HistogramInit", sb.toString());
                    }
                }
            }
        });

        export.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
//                exportRssHistogramsRaw();
                exportTestResults();
            }
        });

        scanIteration.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startSimulation("test_results_2.csv");

            }
        });

        scanFull.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Log.d("Gathering", "Click gather btn");
                startRssGathering("start");
            }
        });
    }

    private void startSimulation(String filename){
        try {
            InputStream inputStream = getAssets().open(filename);
            BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
            String line;

            while ((line = reader.readLine()) != null) {
                String[] tokens = line.split(",");
                if (tokens.length < 3) continue;

                String correctCell = tokens[0];
                scanResultMap.clear();

                for (int i = 2; i < tokens.length; i++) {
                    String entry = tokens[i];
                    int lastColon = entry.lastIndexOf(':');
                    if (lastColon != -1 && lastColon < entry.length() - 1) {
                        String bssid = entry.substring(0, lastColon);
                        String rssiStr = entry.substring(lastColon + 1);
                        try {
                            int rssiIndex = Integer.parseInt(rssiStr);
                            scanResultMap.put(bssid, rssiIndex);
                        } catch (NumberFormatException e) {
                            Log.w("ParseError", "Failed to parse RSSI index: " + rssiStr);
                        }
                    }
                }

                String selectCell = bayes.selectCell(pmf, scanResultMap, priorMap);
                saveSimulationResult(correctCell, selectCell);
            }
            reader.close();
            exportTestResults();
            Log.d("Simulation", "Simulation completed and results exported");

        } catch (IOException e) {
            Log.e("Simulation", "Failed to run simulation with file: " + filename, e);
        }
    }
    private void saveSimulationResult(String correctCell, String cell) {
        StringBuilder line = new StringBuilder();
        line.append(correctCell); // correct cell
        line.append(",");
        line.append(cell); // predicted cell

        for (Map.Entry<String, Integer> entry : scanResultMap.entrySet()) {
            line.append(",").append(entry.getKey()).append(":").append(entry.getValue());
        }

        testResults.add(line.toString());

        Log.d("TestResult", "Saved test result: " + line);
    }


    private void exportTestResults() {
        if (testResults.isEmpty()) {
            Log.d("TestExport", "No test results to export");
            return;
        }

        String filename = "test_results_alg_cell3.csv";

        try (FileOutputStream fos = openFileOutput(filename, Context.MODE_PRIVATE)) {
            for (String line : testResults) {
                fos.write((line + "\n").getBytes());
            }
            Log.d("TestExport", "Exported test results to " + filename);
        } catch (IOException e) {
            e.printStackTrace();
            Log.d("TestExport", "Export failed");
        }
    }

    private void saveTestResult(String cell) {
        StringBuilder line = new StringBuilder();
        line.append(cellOption); // correct cell
        line.append(",");
        line.append(cell); // predicted cell

        for (Map.Entry<String, Integer> entry : scanResultMap.entrySet()) {
            line.append(",").append(entry.getKey()).append(":").append(entry.getValue());
        }

        testResults.add(line.toString());

        Log.d("TestResult", "Saved test result: " + line);
    }

    private void copyAllAssetsToLocal() {
        try {
            String assetSubfolder = "pmf";
            String[] assetFiles = getAssets().list(assetSubfolder);  // list files under assets/pmf/

            if (assetFiles != null) {
                for (String filename : assetFiles) {
                    if (!filename.endsWith(".csv")) continue;

                    File outFile = new File(getFilesDir(), filename);
                    if (!outFile.exists()) {
                        InputStream in = getAssets().open(assetSubfolder + "/" + filename);
                        FileOutputStream out = new FileOutputStream(outFile);

                        byte[] buffer = new byte[1024];
                        int length;
                        while ((length = in.read(buffer)) > 0) {
                            out.write(buffer, 0, length);
                        }
                        out.flush();
                        out.close();
                        in.close();

                        Log.d("AssetCopy", "Copied: " + filename);
                    }
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void startRssGathering(String label) {
        gatheringRss = true;
        currentRssLabel = label;

//        Log.d("RSSGather", "Gathering data for: " + label);

        if (wifiManager != null) {
            // when wifi scan is done and can get data from `getScanResults()`
            IntentFilter filter = new IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION);
            // when filter returns, the `onReceive` will be called
            registerReceiver(wifiReceiver, filter);

            // async
            boolean scanStarted = wifiManager.startScan();

            if (!scanStarted) {
                Toast.makeText(MainActivity.this, "WiFi scan failed", Toast.LENGTH_SHORT).show();
                unregisterReceiver(wifiReceiver);
            }
        } else {
            Toast.makeText(MainActivity.this, "WiFi can no be used", Toast.LENGTH_SHORT).show();
        }
    }

    private int scaleRssiToIndex(int rssi) {
        rssi = Math.max(-90, Math.min(-40, rssi)); // Clamp to [-90, -40]
        return (int) ((rssi + 90) * 255.0 / 50.0);
    }

    // Export histograms as raw counts
    private void exportRssHistogramsRaw() {
        Log.d("HistogramExport", "Exporting histograms as raw counts");
        if (bssidTables.isEmpty()) {
            Toast.makeText(this, "No histograms to export", Toast.LENGTH_SHORT).show();
            return;
        }
        for (Map.Entry<String, Map<String, int[]>> bssidEntry : bssidTables.entrySet()) {
            String bssid = bssidEntry.getKey();
            Map<String, int[]> cellMap = bssidEntry.getValue();

            String filename = "histogram_" + bssid.replace(":", "_") + ".csv";
            try (FileOutputStream fos = openFileOutput(filename, Context.MODE_PRIVATE)) {
                for (Map.Entry<String, int[]> cellEntry : cellMap.entrySet()) {
                    String cellLabel = cellEntry.getKey();
                    int[] histogram = cellEntry.getValue();

                    StringBuilder line = new StringBuilder(cellLabel);
                    for (int count : histogram) {
                        line.append(",").append(count);
                    }
                    line.append("\n");
                    fos.write(line.toString().getBytes());
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        Toast.makeText(this, "Histograms exported (raw counts)", Toast.LENGTH_SHORT).show();
    }


    private void saveRssFeature(List<ScanResult> results) {
        StringBuilder featureBuilder = new StringBuilder();

        if (!Objects.equals(currentRssLabel, "start")) {

            for (ScanResult result : results) {
                String bssid = result.BSSID;
                String ssid = result.SSID;
                int rssi = result.level;
                int index = scaleRssiToIndex(rssi);

                // Vendor check to filter out mobile hotspots
                String vendor = lookupVendorFromBssid(bssid);
                Log.d("Vendor", "SSID: " + ssid + " BSSID: " + bssid + " vendor: " + vendor);
                if (isLikelyMobileHotspot(vendor, ssid)) {
                    Log.d("MobileHotspot", "Skipping mobile hotspot: " + ssid + " BSSID: " + bssid + " vendor: " + vendor);
                    continue;
                }

                // Get or create the table for this BSSID
                Map<String, int[]> cellTable = bssidTables.computeIfAbsent(bssid, k -> new HashMap<>());

                // Get or create histogram for current cell
                int[] histogram = cellTable.computeIfAbsent(currentRssLabel, k -> new int[256]);

                // Increment count in histogram
                histogram[index]++;
            }

            Toast.makeText(MainActivity.this, "RSS features added to memory", Toast.LENGTH_SHORT).show();
        } else {
//            for (ScanResult result: results) {
//                String bssid = result.BSSID;
//                int rssi = result.level;
//
//                String vendor = lookupVendorFromBssid(bssid);
//                String ssid = result.SSID;
//                if (isLikelyMobileHotspot(vendor, ssid)) {
//                    continue;
//                }
//
//                scanResultMap.put(bssid, scaleRssiToIndex(rssi));
//            }
            testData("test_results.csv");
        }
    }

    private void testData(String filename) {
        try {
            InputStream inputStream = getAssets().open(filename);
            BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
            String line;
            int targetLine = 25; // ← 这里指定要读取的哪一行（从0开始）
            int currentLine = 0;

            while ((line = reader.readLine()) != null) {
                if (currentLine == targetLine) {
                    String[] tokens = line.split(",");

                    for (int i = 2; i < tokens.length; i++) {
                        String entry = tokens[i];
                        int lastColon = entry.lastIndexOf(':');
                        if (lastColon != -1 && lastColon < entry.length() - 1) {
                            String bssid = entry.substring(0, lastColon);
                            String rssiStr = entry.substring(lastColon + 1);
                            try {
                                int rssiIndex = Integer.parseInt(rssiStr);
                                scanResultMap.put(bssid, rssiIndex);
                            } catch (NumberFormatException e) {
                                Log.w("ParseError", "Failed to parse RSSI index: " + rssiStr);
                            }
                        }
                    }

                    Log.d("LoadCSV", "Loaded scanResultMap from line " + targetLine);
                    break;
                }
                currentLine++;
            }

            reader.close();
        } catch (IOException e) {
            Log.e("LoadCSV", "Failed to read test_result.csv", e);
        }
    }

    private final Map<String, String> ouiMap = new HashMap<>();

    private void loadOuiDatabase(InputStream inputStream) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
        String line;
        while ((line = reader.readLine()) != null) {
            line = line.trim();
            if (line.contains("(base 16)")) {
                // e.g. 286FB9     (base 16)		Nokia Shanghai Bell Co., Ltd.
                String[] parts = line.split("\\(base 16\\)\\s+");
                if (parts.length == 2) {
                    String hex = parts[0].trim();  // 286FB9
                    String vendor = parts[1].trim();  // Nokia Shanghai Bell Co., Ltd.

                    if (hex.length() == 6) {
                        String prefix = hex.substring(0, 2) + ":" + hex.substring(2, 4) + ":" + hex.substring(4, 6);
                        ouiMap.put(prefix.toUpperCase(), vendor);
                    }
                }
            }
        }
    }

    private String lookupVendorFromBssid(String bssid) {
        String prefix = bssid.toUpperCase().substring(0, 8); // e.g. "AC:CF:85"
        return ouiMap.getOrDefault(prefix, "Unknown");
    }

    private boolean isLikelyMobileHotspot(String vendor, String ssid) {
        vendor = vendor.toLowerCase();
        ssid = ssid.toLowerCase();

        String[] phoneBrands = {
                "apple", "samsung", "huawei", "xiaomi", "oppo", "vivo", "google",
                "realme", "oneplus", "lenovo", "honor", "zte", "meizu"
        };
        for (String brand : phoneBrands) {
            if (vendor.contains(brand) || ssid.contains(brand)) {
                return true;
            }
        }

        // 额外启发式规则
        if (ssid.contains("iphone") || ssid.contains("android") || ssid.contains("mobileap")) {
            return true;
        }

        return false;
    }


}