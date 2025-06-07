package com.sps.locationandaction3;

import android.content.Context;

import static java.lang.Thread.sleep;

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
import java.util.List;

public class MainActivity extends AppCompatActivity implements SensorEventListener {
    //Sensor variables
    private SensorManager sensorManager;
    private Sensor linearAccelerometer;
    private Sensor rotationVectorSensor;
    private float[] rotationMatrix = new float[9];
    private float azimuthRad;

    //UI elements
    private TextView stepsTakenTextView;
    private TextView stepsLengthTextView;
    private Button startStopButton, setPrticleButton;
    private boolean isParticlesInitialized = false;

    //Drawing variables
//    private static final int DOT_RADIUS = 20;
//    private int dotX, dotY;
//    private int width, height;
//    private ShapeDrawable drawable;
//    private Canvas canvas;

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
    private TextView cellLabel;

    //Particle filter variables
    private particleTable particles;
    private particleTable oldParticles; // For resampling
    private ParticleOverlayView particleOverlayView;
    private PolygonView polygonView;
    private LogAdapter adapter;
    private double meanStepLength = 0.8; // Mean step length in meters, later used by adaptive step length detection
    private double noiseStepLength;
    private static final int PARTICLE_COUNT = 200; // Fixed number of particles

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
    }

    private void initializeParticlesOnceReady() {
//        polygonView.getViewTreeObserver().removeOnGlobalLayoutListener(this::initializeParticlesOnceReady);
        polygonView.initializeRegionIfNeeded();
        particles = new particleTable(PARTICLE_COUNT);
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
                noiseStepLength = particleTable.sampleNormal(meanStepLength, 0.05); // Adjust noise level as needed, 0.05 means 99% in [0.67, 0.93] m
                particles.updateParticle(i, (double) p.x, (double) p.y, noiseStepLength, null, 1.0);
            }
        }
    }

    private particleTable checkHitWallAndUpdateMap(particleTable oldParticles, particleTable particles, ParticleOverlayView particleOverlayView, LogAdapter adapter) throws InterruptedException {

        particleTable resampleParticleTable = new particleTable(PARTICLE_COUNT);

        // check if hit the wall
        if (polygonView.anyParticlePathHitsWall(oldParticles, particles)) {
            // resample particles
            if (resample(particles, resampleParticleTable)) {
                // update the particle overlay with the new particles
                particleOverlayView.setParticles(resampleParticleTable);
//                adapter.addLog(new LogEntry("INFO", "Resampled particles", Color.WHITE));
            } else {
                // if resampling failed, log an error
                adapter.addLog(new LogEntry("ERROR", "Resampling failed, no valid particles to sample from", Color.RED));
            }
            return resampleParticleTable;
        } else {
            particleOverlayView.setParticles(particles);
//            adapter.addLog(new LogEntry("INFO", "no particles hit the wall", Color.WHITE));
            return particles; // No resampling needed
        }
    }

    private boolean resample(particleTable oldTable, particleTable newTable) {
        // Resample particles with weight == 0
        for (int i = 0; i < oldTable.getParticleCount(); i++) {
            if (oldTable.getParticle(i).weight == 0.0) {
                // Find a random particle with weight > 0 to sample position from
                List<Integer> validIndices = new ArrayList<>();
                for (int j = 0; j < oldTable.getParticleCount(); j++) {
                    if (oldTable.getParticle(j).weight > 0.0) {
                        validIndices.add(j);
                    }
                }
                if (!validIndices.isEmpty()) {
                    int sampleIndex = validIndices.get((int) (Math.random() * validIndices.size()));
//                    double newX = oldTable.getParticle(sampleIndex).x;
//                    double newY = oldTable.getParticle(sampleIndex).y;
//                    newTable.updateParticle(i, newX, newY, oldTable.getParticle(sampleIndex).distance, oldTable.getParticle(sampleIndex).angle, 1.0);
                    particleTable.Particle refParticle = oldTable.getParticle(sampleIndex);

                    // Try generating nearby position within valid polygon
                    boolean foundValid = false;
                    int maxTries = 10;
                    double newX = refParticle.x;
                    double newY = refParticle.y;
                    for (int attempt = 0; attempt < maxTries; attempt++) {
                        double offsetX = (Math.random() - 0.5) * 10; // ±5 pixel
                        double offsetY = (Math.random() - 0.5) * 10;
                        double candidateX = refParticle.x + offsetX;
                        double candidateY = refParticle.y + offsetY;
                        if (polygonView.isPointInsidePolygon((int) candidateX, (int) candidateY)) {
                            newX = candidateX;
                            newY = candidateY;
                            foundValid = true;
                            break;
                        }
                    }

                    if (!foundValid) {
                        return false; // Failed to find valid nearby point
                    }

                    newTable.updateParticle(i, newX, newY, refParticle.distance, refParticle.angle, 1.0);
                } else {
                    return false; // No valid particles to sample from
                }
            }
        }
        return true; // Resampling successful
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
        if (!isStepCountingActive) return;

        if (event.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values);
            float[] orientation = new float[3];
            SensorManager.getOrientation(rotationMatrix, orientation);
            azimuthRad = orientation[0];
            if (azimuthRad < 0) azimuthRad += (float) (2 * Math.PI); // Normalize to [0, 2π]

            // azimuthRad is the compass heading (0 = North)
            // the up direction in the map is 247 degrees west
            // 0 is to the +x axis, which is up in the screen in landscape mode
            // so we need to adjust the azimuthRad to match the map orientation

            float mapUpRad = (float) Math.toRadians(247);
            azimuthRad = azimuthRad - mapUpRad;
            if (azimuthRad < 0) azimuthRad += (float) (2 * Math.PI); // Normalize again if needed
        }

        if (event.sensor.getType() == Sensor.TYPE_LINEAR_ACCELERATION) {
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

            if (stepDetector.isStep(now, lastStepTimestamp)) {
                stepCounter++;
                lastStepTimestamp = now;
                oldParticles = particles.deepCopy(); // Store old particles for resampling
                particles.moveParticles(azimuthRad);
                try {
                    particles = checkHitWallAndUpdateMap(oldParticles, particles, particleOverlayView, adapter);
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
                particleTable.Particle p = particles.getParticle(0);
//                Log.d("StepMove", "Particle position: x=" + p.x + ", y=" + p.y + ", angle=" + p.angle);
            }

            stepsTakenTextView.setText(String.valueOf(stepCounter));
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No-op
    }
}
