package com.sps.locationandaction2;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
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

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;


public class MainActivity extends AppCompatActivity {
    //    The wifi manager.
    private WifiManager wifiManager;
    Button gather, scanIteration, scanFull;
    Spinner cellSelector;
    ImageView stickMan, mapImage;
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

        cellSelector = findViewById(R.id.cellSelector);
        stickMan = findViewById(R.id.stickManIcon);
        mapImage = findViewById(R.id.mapImage);
        gather = findViewById(R.id.gatherDataBtn);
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
//                TODO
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

    private void saveRssFeature(List<ScanResult> results) {
        StringBuilder featureBuilder = new StringBuilder();
        if (!Objects.equals(currentRssLabel, "start")) {
            for (ScanResult result : results) {
                featureBuilder
                        .append(result.BSSID)
                        .append(":")
                        .append(result.level)
                        .append(";");
            }
            // training data
            String line = featureBuilder.toString() + currentRssLabel + "\n";
            try {
                FileOutputStream fos = openFileOutput("rss_data.csv", Context.MODE_APPEND);
                fos.write(line.getBytes());
                fos.close();
                Toast.makeText(MainActivity.this, "feature has been written", Toast.LENGTH_SHORT).show();
            } catch (IOException e) {
                e.printStackTrace();
            }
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
}