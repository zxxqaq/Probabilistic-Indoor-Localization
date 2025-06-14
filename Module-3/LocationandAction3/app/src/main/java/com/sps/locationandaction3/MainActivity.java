package com.sps.locationandaction3;

import static androidx.core.content.ContextCompat.getSystemService;
import static com.sps.locationandaction3.particleTable.deepCopy;

import android.content.Context;

import android.graphics.Color;
import android.graphics.Point;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity implements SensorEventListener {
    //Sensor variables
    private SensorManager sensorManager;
    private Sensor linearAccelerometer;
    private Sensor rotationVectorSensor;
    private float[] rotationMatrix = new float[9];
    private float azimuthRad;
    private float origin_azimuthRad = 0; // Initial azimuth when the app starts, used to calculate relative azimuth

    //UI elements
    private TextView stepsTakenTextView, cellLabel, stepsLengthTextView;
    private Button startStopButton, setPrticleButton, calibrateButton;
    private boolean isParticlesInitialized = false;

    //Step counting variables
    private boolean isStepCountingActive = false;
    private int stepCounter = 0;
    private long lastStepTimestamp = 0;
    private long lastTimestampNs = 0;
    private static final int RATE_WINDOW = 10;
    private final double[] rateBuffer = new double[RATE_WINDOW];
    private int rateIndex = 0;
    private boolean rateFilled = false;
    private final stepDetector stepDetector = new stepFFT();

    //Particle filter variables
    private particleTable particles;
    private particleTable oldParticles; // For resampling
    private ParticleOverlayView particleOverlayView;
    private PolygonView polygonView;
    private LogAdapter adapter;
    private double meanStepLength = 0.8; // Mean step length in meters, later used by adaptive step length detection
    private double noiseStepLength;
    private float mapUpRad;
    public static final int PARTICLE_COUNT = 1000; // Fixed number of particles

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        stepsTakenTextView = findViewById(R.id.steps_value);
        cellLabel = findViewById(R.id.cell_label);
        stepsLengthTextView = findViewById(R.id.step_length_value);
        startStopButton = findViewById(R.id.start_button);
        setPrticleButton = findViewById(R.id.set_particle_button);
        calibrateButton = findViewById(R.id.calibrate_button);

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        linearAccelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION);
        rotationVectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);

        if (linearAccelerometer == null && rotationVectorSensor == null) {
            Toast.makeText(this, "No linear accelerometer or rotation sensor found!", Toast.LENGTH_LONG).show();
            finish();
        }

        // log table initialization
        RecyclerView recyclerView = findViewById(R.id.logRecyclerView);
        adapter = new LogAdapter();
        recyclerView.setAdapter(adapter);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter.addLog(new LogEntry("INFO", "App started", Color.WHITE));

        // initialize map
        particleOverlayView = findViewById(R.id.particle_overlay);
        polygonView = findViewById(R.id.polygon_view);

        startStopButton.setOnClickListener(v -> {
            if (isParticlesInitialized) {
                isStepCountingActive = !isStepCountingActive;
                if (isStepCountingActive) {
                    lastTimestampNs = 0;  // Prevent stale dt calculation
                    rateIndex = 0;
                    rateFilled = false;
                    stepDetector.setSamplingRate(50.0); // Default sampling rate
                    stepDetector.reset(); // Also clears FFT buffer
                    startStopButton.setText(R.string.btnStop);
                    Toast.makeText(MainActivity.this, "Step counting started", Toast.LENGTH_SHORT).show();
                } else {
                    startStopButton.setText(R.string.btnStart);
                    Toast.makeText(MainActivity.this, "Step counting paused", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(MainActivity.this, "Please initialize particles first", Toast.LENGTH_SHORT).show();
            }
        });

        setPrticleButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!isParticlesInitialized) {
                    isParticlesInitialized = true;
                    Toast.makeText(MainActivity.this, "Particles initialized", Toast.LENGTH_SHORT).show();
                    setPrticleButton.setText(R.string.btnSetParticle);
                } else {
                    Toast.makeText(MainActivity.this, "Particles resetted", Toast.LENGTH_SHORT).show();
                }
                initializeParticlesOnceReady();
            }
        });

        calibrateButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                //add log entry, display current azimuth in degrees
                if (origin_azimuthRad < 0)
                    origin_azimuthRad += (float) (2 * Math.PI); // Normalize to [0, 2π]
                adapter.addLog(new LogEntry("INFO", "Current azimuth: " + Math.toDegrees(origin_azimuthRad) + " degrees", Color.WHITE));
                mapUpRad = (float) (origin_azimuthRad + Math.PI / 2); // Set the map up direction based on current azimuth
                //add log entry, display map up direction in degrees
                adapter.addLog(new LogEntry("INFO", "Map up direction set to " + Math.toDegrees(mapUpRad) + " degrees", Color.WHITE));
            }
        });
    }

    private void initializeParticlesOnceReady() {
//        polygonView.getViewTreeObserver().removeOnGlobalLayoutListener(this::initializeParticlesOnceReady);
        polygonView.initializeRegionIfNeeded();
        particles = new particleTable(PARTICLE_COUNT);
        oldParticles = new particleTable(PARTICLE_COUNT); // Initialize old particles for resampling
        String stepLengthText = meanStepLength + "m";
        stepsLengthTextView.setText(stepLengthText);
        initializeParticles(); // update data table
        particleOverlayView.setParticles(particles); // show particle on map
        adapter.addLog(new LogEntry("INFO", "Particle initialized", Color.WHITE));
    }

    private void initializeParticles() {
        int mapWidth = (int) polygonView.getMapWidth();
        int mapHeight = (int) polygonView.getMapHeight();
        Log.d("Init", "Map dimensions: width=" + mapWidth + ", height=" + mapHeight);
        List<Point> validPoints = new ArrayList<>();

        // 5 pixel grid search for valid points
        for (int x = 0; x < mapWidth; x += 5) {
            for (int y = 0; y < mapHeight; y += 5) {
                if (polygonView.isPointInsidePolygon(x, y)) {
                    validPoints.add(new Point(x, y));
                }
            }
        }

        if (validPoints.size() < PARTICLE_COUNT) {
            Log.e("Init", "Not enough valid points inside polygon");
        } else {
            for (int i = 0; i < PARTICLE_COUNT; i++) {
                Point p = validPoints.get((int) (Math.random() * validPoints.size()));
                noiseStepLength = particleTable.sampleNormal(meanStepLength, 0.1); // Adjust noise level as needed, 0.1 sigma makes 99% in [0.5, 1.1] meters
                particles.updateParticle(i, (double) p.x, (double) p.y, noiseStepLength, null, 1.0);
            }
        }
    }

    private void checkHitWallAndUpdateMap(particleTable oldParticles, particleTable particles, ParticleOverlayView particleOverlayView, LogAdapter adapter) throws InterruptedException {
        // check if hit the wall
        boolean hitWall = false;

        for (int i = 0; i < PARTICLE_COUNT; i++) {
            particleTable.Particle p = particles.getParticle(i);

            if (!polygonView.isPointInsidePolygon(p.x, p.y)) {
                hitWall = true;
                particles.getParticle(i).weight = 0.0; // Set weight to 0 for particles that hit the wall
            }
        }

        if (hitWall) {
            if (resample(particles)) {
                // update the particle overlay with the new particles
                particleOverlayView.setParticles(particles);
                adapter.addLog(new LogEntry("INFO", "Resampled particles", Color.WHITE));
            } else {
                deepCopy(oldParticles, particles);
                particleOverlayView.setParticles(particles);
                adapter.addLog(new LogEntry("ERROR", "Resampling failed, no valid particles to sample from", Color.RED));
            }
        } else {
            particleOverlayView.setParticles(particles);
            adapter.addLog(new LogEntry("INFO", "no particles hit the wall", Color.WHITE));
        }
    }

    private boolean resample(particleTable particles) {
        List<Integer> zeroWeightIndices = new ArrayList<>();
        List<Integer> nonZeroWeightIndices = new ArrayList<>();

        for (int i = 0; i < PARTICLE_COUNT; i++) {
            double weight = particles.getParticle(i).weight;
            if (weight == 0.0) {
                zeroWeightIndices.add(i);
            } else {
                nonZeroWeightIndices.add(i);
            }
        }

        if (zeroWeightIndices.isEmpty()) {
            return true;
        }

        if (nonZeroWeightIndices.isEmpty()) {
            return false;
        }
        // get average distance of all non-zero weight particles
        double totalDistance = 0.0;
        for (int i : nonZeroWeightIndices) {
            totalDistance += particles.getParticle(i).distance;
        }
        double averageDistance = totalDistance / nonZeroWeightIndices.size();
        for (int i : zeroWeightIndices) {

            int sampleIndex = nonZeroWeightIndices.get((int) (Math.random() * nonZeroWeightIndices.size()));
            particleTable.Particle ref = particles.getParticle(sampleIndex);

            // Resample the particle based on a valid particle's position and angle
            // Add some noise to the old particle's distance
            double noiseDistance = particleTable.sampleNormal(averageDistance, 0.05); // Add a small noise to the distance around the reference particle's distance
            particles.updateParticle(i, ref.x, ref.y, noiseDistance, null, 1.0);
        }

        stepsLengthTextView.setText(String.format(Locale.ENGLISH, "%.2fm", averageDistance));
        return true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        sensorManager.registerListener(this, linearAccelerometer, SensorManager.SENSOR_DELAY_FASTEST);
        sensorManager.registerListener(this, rotationVectorSensor, SensorManager.SENSOR_DELAY_FASTEST);
    }

    @Override
    protected void onPause() {
        super.onPause();
        sensorManager.unregisterListener(this);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {

        if (event.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values);
            float[] orientation = new float[3];
            SensorManager.getOrientation(rotationMatrix, orientation);
            origin_azimuthRad = orientation[0];
            if (origin_azimuthRad < 0)
                origin_azimuthRad += (float) (2 * Math.PI); // Normalize to [0, 2π]

            // azimuthRad is the compass heading (0 = North)
            // the up direction in the map is 247 degrees west
            // 0 is to the +x axis, which is up in the screen in landscape mode
            // so we need to adjust the azimuthRad to match the map orientation

            azimuthRad = origin_azimuthRad - mapUpRad;
            if (azimuthRad < 0) azimuthRad += (float) (2 * Math.PI); // Normalize again if needed
        }

        if (event.sensor.getType() == Sensor.TYPE_LINEAR_ACCELERATION) {
            if (!isStepCountingActive) return;
            long now = System.currentTimeMillis();

            // Get the sampling rate in Hz
            if (lastTimestampNs != 0) {
                float dt = (event.timestamp - lastTimestampNs) / 1_000_000_000f;
                double instRate = 1.0 / dt;

                rateBuffer[rateIndex++] = instRate;
                if (rateIndex >= RATE_WINDOW) {
                    rateIndex = 0;
                    rateFilled = true;
                }

                double sum = 0;
                int count = rateFilled ? RATE_WINDOW : rateIndex;
                for (int i = 0; i < count; i++) sum += rateBuffer[i];
                double avgRate = sum / count;

                stepDetector.setSamplingRate(avgRate);
            }
            lastTimestampNs = event.timestamp;

            float magnitude = stepDetector.computeMagnitude(event.values[0], event.values[1], event.values[2]);
            stepDetector.addToBuffer(magnitude);

            if (isParticlesInitialized) {
                if (stepDetector.isStep(now, lastStepTimestamp)) {
                    stepCounter++;
                    lastStepTimestamp = now;
                    deepCopy(particles, oldParticles); // Save old particles for resampling
                    particles.moveParticles(azimuthRad);
                    try {
                        checkHitWallAndUpdateMap(oldParticles, particles, particleOverlayView, adapter);
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }
                    updateCellLabelBasedOnParticles();
                }
            }

            stepsTakenTextView.setText(String.valueOf(stepCounter));
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No-op
    }

    private void updateCellLabelBasedOnParticles() {
        Map<String, Integer> cellCounts = new HashMap<>();
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            particleTable.Particle p = particles.getParticle(i);
            String cell = polygonView.getCellAt(p.x, p.y);
            if (cell != null) {
                cellCounts.put(cell, cellCounts.getOrDefault(cell, 0) + 1);
            }
        }

        // 选出现次数最多的cell
        String mostLikelyCell = null;
        int maxCount = 0;
        for (Map.Entry<String, Integer> entry : cellCounts.entrySet()) {
            if (entry.getValue() > maxCount) {
                mostLikelyCell = entry.getKey();
                maxCount = entry.getValue();
            }
        }

        // Set a reasonable threshold to avoid noise, e.g., more than 20 particles in a cell
        if (mostLikelyCell != null && maxCount > 0.9 * PARTICLE_COUNT) {
            cellLabel.setText("Cell: " + mostLikelyCell);
        } else {
            cellLabel.setText("Cell: Unknown");
        }
    }
}
