package com.sps.locationandaction2;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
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
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.io.IOException;
import java.util.function.Consumer;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class MainActivity extends AppCompatActivity {
    //    The wifi manager.
    private WifiManager wifiManager;
    Button gather, export, scanIteration, scanFull;
    Spinner cellSelector;
    ImageView stickMan, mapImage;
    private final Map<String, Map<String, int[]>> bssidTables = new HashMap<>();
    private boolean gatheringRss = false;
    private String featureRss = "";
    private String currentLabel = "";
    private String currentRssLabel = "";

    private final BroadcastReceiver wifiReceiver = new BroadcastReceiver() {

        @RequiresPermission(allOf = {Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_WIFI_STATE, Manifest.permission.CHANGE_WIFI_STATE, Manifest.permission.ACCESS_COARSE_LOCATION})
        @Override
        public void onReceive(Context context, Intent intent) {
            List<ScanResult> results = wifiManager.getScanResults();
            saveRssFeature(results);
            gatheringRss = false;
            unregisterReceiver(this);
        }
    };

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
            loadOuiDatabase(getAssets().open("oui.txt"));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        cellSelector = findViewById(R.id.cellSelector);
        stickMan = findViewById(R.id.stickManIcon);
        mapImage = findViewById(R.id.mapImage);
        gather = findViewById(R.id.gatherDataBtn);
        export = findViewById(R.id.exportDataBtn);
        scanIteration = findViewById(R.id.scanBtnIteration);
        scanFull = findViewById(R.id.scanBtnFullRun);

        stickManPosition positioner = new stickManPosition();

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
                String selectedCell = parent.getItemAtPosition(position).toString();
                positioner.placeStickMan(selectedCell, stickMan, mapImage);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                stickMan.setVisibility(View.INVISIBLE);
            }
        });


        gather.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String selectedCell = cellSelector.getSelectedItem().toString();
                startRssGathering(selectedCell);
            }
        });

        export.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                exportRssHistograms();
            }
        });

        scanIteration.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
//                TODO
            }
        });

        scanFull.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
//                TODO
            }
        });
    }

    private void copyAllAssetsToLocal() {
        try {
            String[] assetFiles = getAssets().list("");  // root directory
            if (assetFiles != null) {
                for (String filename : assetFiles) {
                    // 忽略目录（可选）
                    if (!filename.endsWith(".csv")) continue; // only copy csv file

                    File outFile = new File(getFilesDir(), filename);
                    if (!outFile.exists()) {
                        InputStream in = getAssets().open(filename);
                        FileOutputStream out = new FileOutputStream(outFile);

                        byte[] buffer = new byte[1024];
                        int length;
                        while ((length = in.read(buffer)) > 0) {
                            out.write(buffer, 0, length);
                        }
                        out.flush();
                        out.close();
                        in.close();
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

        Log.d("RSSGather", "Gathering data for: " + label);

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

    private void exportRssHistograms() {
        for (Map.Entry<String, Map<String, int[]>> bssidEntry : bssidTables.entrySet()) {
            String bssid = bssidEntry.getKey();
            Map<String, int[]> cellMap = bssidEntry.getValue();

            String filename = "histogram_" + bssid.replace(":", "_") + ".csv";
            try (FileOutputStream fos = openFileOutput(filename, Context.MODE_PRIVATE)) {
                for (Map.Entry<String, int[]> cellEntry : cellMap.entrySet()) {
                    String cellLabel = cellEntry.getKey();
                    int[] histogram = cellEntry.getValue();

                    int total = 0;
                    for (int count : histogram) {
                        total += count;
                    }

                    // Skip empty histograms
                    if (total == 0) continue;

                    StringBuilder line = new StringBuilder(cellLabel);
                    for (int count : histogram) {
                        float proportion = (float) count / total;
                        line.append(",").append(String.format("%.6f", proportion)); // 6 decimal precision
                    }
                    line.append("\n");
                    fos.write(line.toString().getBytes());
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        Toast.makeText(this, "Normalized histograms exported", Toast.LENGTH_SHORT).show();
    }

    private void saveRssFeature(List<ScanResult> results) {
        StringBuilder featureBuilder = new StringBuilder();
        if (!Objects.equals(currentRssLabel, "start")) {
            for (ScanResult result : results) {
                String bssid = result.BSSID;
                String ssid = result.SSID;
                int rssi = result.level;
                int index = scaleRssiToIndex(rssi);
//                Vendor check to filter out mobile hotspots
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
            String[] selectedBssids = WifiBSSID.BSSID_ARRAY;
            Map<String, Integer> bssidMap = new LinkedHashMap<>(); // use linked map to maintain order
            for (String bssid : selectedBssids) {
                bssidMap.put(bssid, -100); // initialize with a low value
            }

            for (ScanResult result : results) {
                if (bssidMap.containsKey(result.BSSID)) {
                    bssidMap.put(result.BSSID, result.level);
                }
            }

            featureRss = TextUtils.join(",", bssidMap.values());
            Log.d("FEATURE_RSS", "Collected featureRss: " + featureRss);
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