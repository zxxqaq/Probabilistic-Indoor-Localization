package com.sps.locationandaction3;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Point;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.OvalShape;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.util.Log;
import android.view.Display;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity implements SensorEventListener {
    //Sensor variables
    private SensorManager sensorManager;
    private Sensor linearAccelerometer;
    private Sensor rotationVectorSensor;
    private float[] rotationMatrix = new float[9];
    private float azimuthRad;

    //UI elements
    private TextView stepsTakenTextView;
    private Button startStopButton;

    //Drawing variables
    private static final int DOT_RADIUS = 20;
    private int dotX, dotY;
    private int width, height;
    private ShapeDrawable drawable;
    private Canvas canvas;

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
    private double noiseStepLength;
    private static final int PARTICLE_COUNT = 1; // Fixed number of particles
    private static final int PIXELS_PER_METER = 100; // adjust as needed

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        stepsTakenTextView = findViewById(R.id.tv_stepsTaken);
        startStopButton = findViewById(R.id.btn_start);

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        linearAccelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION);
        rotationVectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);

        if (linearAccelerometer == null) {
            Toast.makeText(this, "No linear accelerometer found!", Toast.LENGTH_LONG).show();
            finish();
        }

        // get the screen dimensions
        Display display = getWindowManager().getDefaultDisplay();
        Point size = new Point();
        display.getSize(size);
        width = size.x;
        height = size.y;
        dotX = width / 2;
        dotY = height / 2;
        drawDot();

        resetSteps();

        particles = new particleTable(PARTICLE_COUNT);
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            noiseStepLength = particleTable.sampleNormal(0.8,0.05); // Adjust noise level as needed
            particles.updateParticle(i, (double) dotX / PIXELS_PER_METER, (double) dotY / PIXELS_PER_METER, noiseStepLength, 0.0, 1.0);
        }
    }

    private void drawDot() {
//        Log.d("StepMove", "dotX: " + dotX + ", dotY: " + dotY);
        // create a drawable object
        drawable = new ShapeDrawable(new OvalShape());
        drawable.getPaint().setColor(Color.BLUE);
        drawable.setBounds(dotX - DOT_RADIUS, dotY - DOT_RADIUS, dotX + DOT_RADIUS, dotY + DOT_RADIUS);

        // create a canvas
        ImageView canvasView = (ImageView) findViewById(R.id.canvas);
        Bitmap blankBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        canvas = new Canvas(blankBitmap);
        canvasView.setImageBitmap(blankBitmap);

        // draw the object
        drawable.draw(canvas);
    }

    private void resetSteps() {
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

        // Long click to reset steps and particle position, all particles to center
        startStopButton.setOnLongClickListener(v -> {
            stepCounter = 0;
            stepDetector.reset();
            lastStepTimestamp = 0;
            dotX = width / 2;
            dotY = height / 2;
            for (int i = 0; i < PARTICLE_COUNT; i++) {
                noiseStepLength = particleTable.sampleNormal(0.8,0.05); // Adjust noise level as needed
                particles.updateParticle(i, (double) dotX / PIXELS_PER_METER, (double) dotY / PIXELS_PER_METER, noiseStepLength, 0.0, 1.0);
            }
            drawDot();
            Toast.makeText(MainActivity.this, "Step reset", Toast.LENGTH_SHORT).show();
            return true;
        });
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
            if (azimuthRad < 0) azimuthRad+= (float) (2 * Math.PI); // Normalize to [0, 2π]
            // azimuthRad is the compass heading (0 = North)
            // 0 is to the +x axis, which is up in the screen in landscape mode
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
                particles.moveParticles(azimuthRad);
                particleTable.Particle p = particles.getParticle(0);
                Log.d("StepMove", "Particle position: x=" + p.x + ", y=" + p.y + ", angle=" + p.angle);
                dotX = (int) (p.x * PIXELS_PER_METER);
                dotY = (int) (p.y * PIXELS_PER_METER);
                drawDot();
            }

            stepsTakenTextView.setText(String.valueOf(stepCounter));
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No-op
    }
}
