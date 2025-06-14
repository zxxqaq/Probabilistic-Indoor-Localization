// File: stepAccStddev.java
package com.sps.locationandaction3;

public class stepAccStddev implements stepDetector {

    private static final int WINDOW_SIZE = 20;
    private static final double STEP_STDDEV_THRESHOLD = 0.4d;
    private static final double TURN_STDDEV_THRESHOLD = 1.0d;
    private static final long STEP_DEBOUNCE_MS = 1000;

    private final float[] magHistory = new float[WINDOW_SIZE];
    private int magIndex = 0;
    private boolean magFilled = false;
    private double lastStdDev = 0;

    @Override
    public void reset() {
        magIndex = 0;
        magFilled = false;
    }

    @Override
    public float computeMagnitude(float x, float y, float z) {
        return (float) Math.sqrt(x * x + y * y + z * z);
    }

    @Override
    public void addToBuffer(float magnitude) {
        magHistory[magIndex] = magnitude;
        magIndex = (magIndex + 1) % WINDOW_SIZE;
        if (magIndex == 0) magFilled = true;
    }

    @Override
    public boolean isStep(long now, long lastStepTimestamp) {
        if (!magFilled) return false;

        double mean = 0;
        for (float val : magHistory) mean += val;
        mean /= WINDOW_SIZE;

        double variance = 0;
        for (float val : magHistory) {
            double diff = val - mean;
            variance += diff * diff;
        }
        variance /= WINDOW_SIZE;

        lastStdDev = Math.sqrt(variance);

        return lastStdDev > STEP_STDDEV_THRESHOLD &&
                lastStdDev < TURN_STDDEV_THRESHOLD &&
                (now - lastStepTimestamp) > STEP_DEBOUNCE_MS;
    }

    @Override
    public double getLastStdDev() {
        return lastStdDev;
    }

    @Override
    public void setSamplingRate(double rate) {
        // Not used in this implementation
    }
}
