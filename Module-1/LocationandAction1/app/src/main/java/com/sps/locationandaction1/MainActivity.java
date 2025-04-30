package com.sps.locationandaction1;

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
import android.location.LocationManager;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.RequiresPermission;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.FileOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class MainActivity extends AppCompatActivity implements SensorEventListener {

    private static final int K = 10;
    private static final String LOCAL_CSV_FILE_NAME = "acc_data.csv";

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
     * The wifi info.
     */
    private WifiInfo wifiInfo;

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

    private TextView maxMinX, maxMinY, maxMinZ, accLabel, accPrediction;

    Button gatherMov, gatherStill, gatherJump, start, gatherCell1, stopGatherRss;

    private boolean gathering = false;
    private boolean gatheringRss = false;
    private long gatherStartTime = 0;

    private float maxX, maxY, maxZ;
    private float minX, minY, minZ;

    // For distinguishing mov/still
    private String currentLabel = "";
    private String featureStart = "";
    private String featureStartRss = "";

    private String currentRssLabel = "";
    private Handler rssHandler = new Handler();
    private Runnable rssScanRunnable;

    private final BroadcastReceiver wifiReceiver = new BroadcastReceiver() {

        @RequiresPermission(allOf = {Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_WIFI_STATE, Manifest.permission.CHANGE_WIFI_STATE, Manifest.permission.ACCESS_COARSE_LOCATION})
        @Override
        public void onReceive(Context context, Intent intent) {
            List<ScanResult> results = wifiManager.getScanResults();
            saveRssFeature(results);
            unregisterReceiver(this);
        }
    };

//    private void checkAndRequestWifiPermission() {
//        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
//                != PackageManager.PERMISSION_GRANTED) {
//            ActivityCompat.requestPermissions(this,
//                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 123);
//        }
//    }
//
//    @Override
//    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
//        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
//        if (requestCode == 123) {
//            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
//                Toast.makeText(this, "已授权位置权限（可用于 WiFi 扫描）", Toast.LENGTH_SHORT).show();
//            } else {
//                Toast.makeText(this, "未授权位置权限，WiFi 扫描将失败", Toast.LENGTH_LONG).show();
//            }
//        }
//    }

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

        // Copy the CSV file from assets to local storage
//        copyAssetToLocalStorage();
        copyAllAssetsToLocal();

        // Set the text fields.
        maxMinX = findViewById(R.id.maxMinX);
        maxMinY = findViewById(R.id.maxMinY);
        maxMinZ = findViewById(R.id.maxMinZ);
        accLabel = findViewById(R.id.accLabel);
        accPrediction = findViewById(R.id.accPrediction);

        // Set Buttons
        gatherMov = findViewById(R.id.gatherMov);
        gatherStill = findViewById(R.id.gatherStill);
        gatherJump = findViewById(R.id.gatherJump);
        gatherCell1 = findViewById(R.id.gatherCell1);
        stopGatherRss = findViewById(R.id.stopGatherRss);
        start = findViewById(R.id.startButton);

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

//        checkAndRequestWifiPermission();
        // Set the wifi manager
        wifiManager = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);

        gatherMov.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startGathering("move"); // "move" label
            }
        });

        gatherStill.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startGathering("still"); // "still" label
            }
        });

        gatherJump.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startGathering("jump"); // "jump" label
            }
        });

        gatherCell1.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { startRssGathering("cell1");}
        });

        stopGatherRss.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stopGatherRss();
            }
        });

        start.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Start the gathering process
                startGathering("start"); // "start" label
                accPrediction.setText(getString(R.string.activity_gathering));

                // Wait until gathering is false (5 seconds after gathering starts)
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        // Wait until gathering is false (meaning feature collection is complete)
                        while (gathering) {
                            try {
                                Thread.sleep(100); // Check every 100ms
                            } catch (InterruptedException e) {
                                e.printStackTrace();
                            }
                        }

                        // Once gathering is done, perform the KNN algorithm
                        String label = knn(featureStart);
                        if (label == null || label.isEmpty()) {
                            label = "Unknown";
                        }

                        // Update the UI on the main thread
                        String finalLabel;
                        switch (label) {
                            case "still":
                                finalLabel = getString(R.string.activity_still); // Use string resource for "STILL"
                                break;
                            case "move":
                                finalLabel = getString(R.string.activity_moving); // Use string resource for "MOVING"
                                break;
                            case "jump":
                                finalLabel = getString(R.string.activity_jumping); // Use string resource for "JUMPING"
                                break;
                            default:
                                finalLabel = getString(R.string.activity_none); // Default label if the label doesn't match
                                break;
                        }
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                accPrediction.setText(finalLabel); // Display the predicted label
                            }
                        });
                    }
                }).start();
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
    private void copyAssetToLocalStorage() {
        File file = new File(getFilesDir(), LOCAL_CSV_FILE_NAME);

        // Check if the file already exists
        if (!file.exists()) {
            try {
                // Open the CSV file from the assets folder
                InputStream inputStream = getAssets().open(LOCAL_CSV_FILE_NAME);
                FileOutputStream outputStream = new FileOutputStream(file);

                // Copy the content from assets to local file
                byte[] buffer = new byte[1024];
                int length;
                while ((length = inputStream.read(buffer)) > 0) {
                    outputStream.write(buffer, 0, length);
                }

                // Close the streams
                outputStream.flush();
                outputStream.close();
                inputStream.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private void startRssGathering(String label) {
        gatheringRss = true;
        currentRssLabel = label;

        rssScanRunnable = new Runnable() {
            @Override
            public void run() {
                if (gatheringRss) {
                    if (wifiManager != null) {
                        // when wifi scan is done and can get data from `getScanResults()`
                        IntentFilter filter = new IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION);
                        // when filter returns, the `onReceive` will be called
                        registerReceiver(wifiReceiver, filter);

                        // async
                        boolean scanStarted = wifiManager.startScan();

                        if (!scanStarted){
                            Toast.makeText(MainActivity.this, "WiFi scan failed", Toast.LENGTH_SHORT).show();
                            unregisterReceiver(wifiReceiver);
                        }
                    }else {
                        Toast.makeText(MainActivity.this, "WiFi can no be used", Toast.LENGTH_SHORT).show();
                    }

                    // sample every 2s
                    rssHandler.postDelayed(this, 2000);
                }
            }
        };
        rssHandler.post(rssScanRunnable);
    }

    private void stopGatherRss() {
        gatheringRss = false;
        rssHandler.removeCallbacks(rssScanRunnable);
    }
    private void startGathering(String label) {
        gathering = true;
        gatherStartTime = System.currentTimeMillis();
        currentLabel = label;
        // Reset the text fields
        String zero = "0.000";
        maxMinX.setText(zero);
        maxMinY.setText(zero);
        maxMinZ.setText(zero);
        accLabel.setText(currentLabel);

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

        // Display max/min values
        maxMinZ.setText(String.format(Locale.US, "%.3f", diffX));
        maxMinY.setText(String.format(Locale.US, "%.3f", diffY));
        maxMinX.setText(String.format(Locale.US, "%.3f", diffZ));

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
            } catch (Exception e) {
                e.printStackTrace();
            }
        } else {
            featureStart =
                    diffX + "," +
                            diffY + "," +
                            diffZ;
        }
    }

    private void saveRssFeature(List<ScanResult> results) {
        StringBuilder featureBuilder = new StringBuilder();

        for (ScanResult result : results) {
            featureBuilder
                    .append(result.BSSID)
                    .append(":")
                    .append(result.level)
                    .append(";");
        }

        if (!Objects.equals(currentRssLabel, "start")) {
            // training data
            String line = featureBuilder.toString() + currentRssLabel + "\n";
            try {
                FileOutputStream fos = openFileOutput("rss_data.csv", Context.MODE_APPEND);
                fos.write(line.getBytes());
                fos.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        } else {
            featureStartRss = featureBuilder.toString();
        }
    }

    private String knn(String feature) {
        class Neighbor {
            float distance;
            String label;

            Neighbor(float distance, String label) {
                this.distance = distance;
                this.label = label;
            }
        }

        java.util.List<Neighbor> neighbors = new java.util.ArrayList<>();

        try {
            // Open and read the acc_data.csv
            java.io.BufferedReader reader = new java.io.BufferedReader(
                    new java.io.InputStreamReader(openFileInput("acc_data.csv")));

            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts.length != 4) continue;

                float trainX = Float.parseFloat(parts[0]);
                float trainY = Float.parseFloat(parts[1]);
                float trainZ = Float.parseFloat(parts[2]);
                String label = parts[3];

                String[] featureParts = feature.split(",");
                if (featureParts.length != 3) continue;

                float testX = Float.parseFloat(featureParts[0]);
                float testY = Float.parseFloat(featureParts[1]);
                float testZ = Float.parseFloat(featureParts[2]);

                // Calculate Euclidean distance
                float distance = (float) Math.sqrt(
                        Math.pow(trainX - testX, 2) +
                                Math.pow(trainY - testY, 2) +
                                Math.pow(trainZ - testZ, 2)
                );

                // Add this neighbor
                neighbors.add(new Neighbor(distance, label));
            }
            reader.close();
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Sort neighbors by distance
        neighbors.sort((n1, n2) -> Float.compare(n1.distance, n2.distance));

        // Count the most frequent label among the top-k neighbors
        java.util.Map<String, Integer> labelCounts = new java.util.HashMap<>();
        for (int i = 0; i < Math.min(MainActivity.K, neighbors.size()); i++) {
            String label = neighbors.get(i).label;
            labelCounts.put(label, labelCounts.getOrDefault(label, 0) + 1);
        }

        // Find the label with the maximum count
        String predictedLabel = "";
        int maxCount = 0;
        for (java.util.Map.Entry<String, Integer> entry : labelCounts.entrySet()) {
            if (entry.getValue() > maxCount) {
                maxCount = entry.getValue();
                predictedLabel = entry.getKey();
            }
        }

        return predictedLabel;
    }

}