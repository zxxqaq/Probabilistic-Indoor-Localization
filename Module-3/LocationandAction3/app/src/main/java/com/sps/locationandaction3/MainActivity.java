package com.sps.locationandaction3;

import android.content.Context;
import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity implements SensorEventListener {

    private SensorManager sensorManager;
    private Sensor linearAccelerometer;

    private TextView stepsTakenTextView;
    private boolean isStepCountingActive = false;

    private int stepCounter = 0;
    private long lastStepTimestamp = 0;
    private long lastTimestampNs = 0;
    private static final int RATE_WINDOW = 10;
    private final double[] rateBuffer = new double[RATE_WINDOW];
    private int rateIndex = 0;
    private boolean rateFilled = false;

//    private final stepDetector stepDetector = new stepAccStddev();
    private final stepDetector stepDetector = new stepFFT();


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        stepsTakenTextView = findViewById(R.id.tv_stepsTaken);

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        linearAccelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION);

        if (linearAccelerometer == null) {
            Toast.makeText(this, "No linear accelerometer found!", Toast.LENGTH_LONG).show();
            finish();
        }

        stepsTakenTextView.setBackgroundColor(Color.parseColor("#FFCDD2")); // light red
        resetSteps();
    }

    private void resetSteps() {
        stepsTakenTextView.setOnClickListener(v -> {
            isStepCountingActive = !isStepCountingActive;
            if (isStepCountingActive) {
                lastTimestampNs = 0;  // Prevent stale dt calculation
                rateIndex = 0;
                rateFilled = false;
                stepDetector.setSamplingRate(50.0); // Default sampling rate
                stepDetector.reset(); // Also clears FFT buffer
                stepsTakenTextView.setBackgroundColor(Color.parseColor("#C8E6C9")); // light green
                stepsTakenTextView.setTextColor(Color.BLACK);
                Toast.makeText(MainActivity.this, "Step counting started", Toast.LENGTH_SHORT).show();
            } else {
                stepsTakenTextView.setBackgroundColor(Color.parseColor("#FFCDD2")); // light red
                stepsTakenTextView.setTextColor(Color.DKGRAY);
                Toast.makeText(MainActivity.this, "Step counting paused", Toast.LENGTH_SHORT).show();
            }
        });

        stepsTakenTextView.setOnLongClickListener(v -> {
            stepCounter = 0;
            stepsTakenTextView.setText("0");
            stepDetector.reset();
            lastStepTimestamp = 0;
            return true;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        sensorManager.registerListener(this, linearAccelerometer, SensorManager.SENSOR_DELAY_FASTEST);
    }

    @Override
    protected void onPause() {
        super.onPause();
        sensorManager.unregisterListener(this);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (!isStepCountingActive) return;

        if (event.sensor.getType() == Sensor.TYPE_LINEAR_ACCELERATION) {
            long now = System.currentTimeMillis();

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
            }

            stepsTakenTextView.setText(String.valueOf(stepCounter));
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No-op
    }
}
