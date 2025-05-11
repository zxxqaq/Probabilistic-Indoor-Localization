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
import android.widget.Button;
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


public class MainActivity extends AppCompatActivity implements SensorEventListener {
    private static final int K = 10; // Number of neighbors to consider
    /**
     * The sensor manager object.
     */
    private SensorManager sensorManager;
    /**
     * The accelerometer.
     */
    private Sensor accelerometer;
    /**
     * The wifi manager.
     */
    private WifiManager wifiManager;
    /**
     * Accelerometer x value
     */
    private float aX = 0;
    /**
     * Accelerometer y value
     */
    private float aY = 0;
    /**
     * Accelerometer z value
     */
    private float aZ = 0;
    private TextView accPrediction;
    Button gather, test;
    Spinner cellSelector;
    private boolean gathering = false;
    private boolean gatheringRss = false;
    private long gatherStartTime = 0;
    private float maxX, maxY, maxZ;
    private float minX, minY, minZ;
    // For distinguishing mov/still
    private String featureAcc = "";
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
        gather = findViewById(R.id.gatherDataBtn);
        test = findViewById(R.id.startTestingBtn);

        // Set the sensor manager
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);

        // if the default accelerometer exists
        if (sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null) {
            // set accelerometer
            accelerometer = sensorManager
                    .getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            // register 'this' as a listener that updates values. Each time a sensor value changes,
            // the method 'onSensorChanged()' is called.
            sensorManager.registerListener(this, accelerometer,
                    SensorManager.SENSOR_DELAY_NORMAL);
        } else {
            // No accelerometer!
        }

        // ask for permission to access the location (wifi scan)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 1);
        }

        // Set the wifi manager
        wifiManager = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);

        gather.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String selectedCell = cellSelector.getSelectedItem().toString();
                startRssGathering(selectedCell);
            }
        });

        test.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startPrediction();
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

    private void startPrediction() {
        startGathering("start");
        startRssGathering("start");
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

    private void startGathering(String label) {
        gathering = true;
        gatherStartTime = System.currentTimeMillis();
        currentLabel = label;

        maxX = maxY = maxZ = Float.NEGATIVE_INFINITY;
        minX = minY = minZ = Float.POSITIVE_INFINITY;
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Do nothing.
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        // get the the x,y,z values of the accelerometer
        aX = event.values[0];
        aY = event.values[1];
        aZ = event.values[2];

        if (gathering) {
            // Update max values
            if (aX > maxX) maxX = aX;
            if (aY > maxY) maxY = aY;
            if (aZ > maxZ) maxZ = aZ;

            // Update min values
            if (aX < minX) minX = aX;
            if (aY < minY) minY = aY;
            if (aZ < minZ) minZ = aZ;

            // Check if 5 seconds passed
            if (System.currentTimeMillis() - gatherStartTime >= 5000) {
                gathering = false;
                saveFeature();
            }
        }
    }

    private void saveFeature() {
        // Calculate max/min differences
        float diffX = Math.abs(maxX - minX);
        float diffY = Math.abs(maxY - minY);
        float diffZ = Math.abs(maxZ - minZ);

        // Save the feature to a CSV file. Format: "diffX,diffY,diffZ,label"
        if (!Objects.equals(currentLabel, "start")) {
            String featureLocal =
                    diffX + "," +
                            diffY + "," +
                            diffZ + "," +
                            currentLabel + "\n";
            try {
                FileOutputStream fos = openFileOutput("acc_data.csv", Context.MODE_APPEND);
                fos.write(featureLocal.getBytes());
                fos.close();
                Toast.makeText(MainActivity.this, "feature has been written", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                e.printStackTrace();
            }
        } else {
            featureAcc =
                    diffX + "," +
                            diffY + "," +
                            diffZ;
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

    private String knn(String feature, String filename, int dimensions) {
        class Neighbor {
            float distance;
            String label;

            Neighbor(float distance, String label) {
                this.distance = distance;
                this.label = label;
            }
        }

        List<Neighbor> neighbors = new java.util.ArrayList<>();

        try {
            java.io.BufferedReader reader = new java.io.BufferedReader(
                    new java.io.InputStreamReader(openFileInput(filename)));

            String line;
            String[] featureParts = feature.split(",");
            if (featureParts.length != dimensions) return "";

            float[] testValues = new float[dimensions];
            for (int i = 0; i < dimensions; i++) {
                testValues[i] = Float.parseFloat(featureParts[i]);
            }

            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts.length != dimensions + 1) continue;

                float[] trainValues = new float[dimensions];
                for (int i = 0; i < dimensions; i++) {
                    trainValues[i] = Float.parseFloat(parts[i]);
                }
                String label = parts[dimensions];

                // Calculate Euclidean distance
                float sum = 0;
                for (int i = 0; i < dimensions; i++) {
                    sum += Math.pow(trainValues[i] - testValues[i], 2);
                }
                float distance = (float) Math.sqrt(sum);

                neighbors.add(new Neighbor(distance, label));
            }
            reader.close();
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Sort by distance
        neighbors.sort((n1, n2) -> Float.compare(n1.distance, n2.distance));

        // Count labels
        Map<String, Integer> labelCounts = new java.util.HashMap<>();
        for (int i = 0; i < Math.min(MainActivity.K, neighbors.size()); i++) {
            String label = neighbors.get(i).label;
            labelCounts.put(label, labelCounts.getOrDefault(label, 0) + 1);
        }

        // Find most common label
        String predictedLabel = "";
        int maxCount = 0;
        for (Map.Entry<String, Integer> entry : labelCounts.entrySet()) {
            if (entry.getValue() > maxCount) {
                maxCount = entry.getValue();
                predictedLabel = entry.getKey();
            }
        }
        return predictedLabel;
    }
}