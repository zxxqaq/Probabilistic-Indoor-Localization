package com.sps.locationandaction3;

import android.util.Log;

import java.util.Arrays;

public class stepFFT implements stepDetector {
    private static final int WINDOW_SIZE = 512;
    private static final double STEP_FREQUENCY_LOW = 0.8;
    private static final double STEP_FREQUENCY_HIGH = 4.0;
    private static long STEP_DEBOUNCE_MS = 1000;
    private int continuousWalkingCount = 0; // count of continuous walking steps
    private static final double MIN_PEAK_THRESHOLD_CHANGE_PACE = 160.0; // tune this value
    private static final double MIN_PEAK_THRESHOLD_CONTINUOUS_WALKING = 120.0; // tune this value
    private double minPeakThreshold = MIN_PEAK_THRESHOLD_CHANGE_PACE;

    private double samplingRate = 50.0;

    private final double[] magWindow = new double[WINDOW_SIZE];
    private int index = 0;
    private boolean filled = false;

    @Override
    public void reset() {
        index = 0;
        // Clear the magnitude window
        Arrays.fill(magWindow, 0);
        filled = false;
    }

    @Override
    public float computeMagnitude(float x, float y, float z) {
        return (float) Math.sqrt(x * x + y * y + z * z);
    }

    @Override
    public void addToBuffer(float magnitude) {
        magWindow[index++] = magnitude;
        if (index >= WINDOW_SIZE) {
            index = 0;
            filled = true;
        }
    }

    @Override
    public boolean isStep(long now, long lastStepTimestamp) {
        if (!filled) return false;

        // Compute variance of magnitudes to avoid flat/noisy signals
        double mean = 0;
        for (double v : magWindow) mean += v;
        mean /= WINDOW_SIZE;
        double variance = 0;
        for (double v : magWindow) {
            double diff = v - mean;
            variance += diff * diff;
        }
        variance /= WINDOW_SIZE;
        if (variance < 0.1 || variance > 2.0)
            return false; // low variance means no meaningful movement, high variance means from moving to still or vice versa

        double[] real = magWindow.clone();
        double[] imag = new double[WINDOW_SIZE];
        fft(real, imag);

        double[] fftMag = new double[WINDOW_SIZE / 2];
        for (int i = 0; i < fftMag.length; i++) {
            fftMag[i] = Math.sqrt(real[i] * real[i] + imag[i] * imag[i]);
        }

        int lowIndex = (int) Math.floor(STEP_FREQUENCY_LOW * WINDOW_SIZE / samplingRate);
        int highIndex = (int) Math.ceil(STEP_FREQUENCY_HIGH * WINDOW_SIZE / samplingRate);

        int peakIndex = -1;
        double peakValue = 0;
        for (int i = lowIndex; i <= highIndex; i++) {
            if (fftMag[i] > peakValue) {
                peakValue = fftMag[i];
                peakIndex = i;
            }
        }

        if (peakIndex != -1
                && peakValue > minPeakThreshold
                && (now - lastStepTimestamp) > STEP_DEBOUNCE_MS) {
            double freq = peakIndex * samplingRate / WINDOW_SIZE;
            //update STEP_DEBOUNCE_MS as 1/freq to avoid too frequent steps
            STEP_DEBOUNCE_MS = (long) (1000 / freq); // update debounce time based on frequency
            if (STEP_DEBOUNCE_MS - 500 < (now - lastStepTimestamp) || (now - lastStepTimestamp) < STEP_DEBOUNCE_MS + 500) {
                continuousWalkingCount++;
                if (continuousWalkingCount >= 5) {
                    Log.d("StepDetectionFFT", "Continuous walking detected, count: " + continuousWalkingCount);
                    minPeakThreshold = MIN_PEAK_THRESHOLD_CONTINUOUS_WALKING; // use lower threshold for continuous walking
                }
            } else {
                continuousWalkingCount = 0; // reset count if step is not detected within debounce time
                minPeakThreshold = MIN_PEAK_THRESHOLD_CHANGE_PACE; // revert to higher threshold for change of pace
            }

            Log.d("StepDetectionFFT", "Step via FFT: freq=" +
                    freq + "Hz, mag=" + peakValue
                    + ", time since last step=" + (now - lastStepTimestamp) + "ms"
                    + ", variance=" + variance);
            return true;
        }

        return false;
    }

    @Override
    public double getLastStdDev() {
        return 0; // Not used in FFT mode
    }

    @Override
    public void setSamplingRate(double rate) {
        if (rate > 0) this.samplingRate = rate;
    }

    //GPT have failed to teach me what is Cooley–Tukey FFT algorithm and butterfly calculation, so this code is GPT magic
    private void fft(double[] real, double[] imag) {
        int n = real.length;
        int levels = 31 - Integer.numberOfLeadingZeros(n);
        for (int i = 0; i < n; i++) {
            int j = Integer.reverse(i) >>> (32 - levels);
            if (j > i) {
                double tempR = real[i], tempI = imag[i];
                real[i] = real[j];
                imag[i] = imag[j];
                real[j] = tempR;
                imag[j] = tempI;
            }
        }

        for (int size = 2; size <= n; size *= 2) {
            double angle = -2 * Math.PI / size;
            double wRealStep = Math.cos(angle), wImagStep = Math.sin(angle);
            for (int i = 0; i < n; i += size) {
                double wReal = 1, wImag = 0;
                for (int j = 0; j < size / 2; j++) {
                    int even = i + j;
                    int odd = i + j + size / 2;
                    double tReal = wReal * real[odd] - wImag * imag[odd];
                    double tImag = wReal * imag[odd] + wImag * real[odd];
                    real[odd] = real[even] - tReal;
                    imag[odd] = imag[even] - tImag;
                    real[even] += tReal;
                    imag[even] += tImag;
                    double wTemp = wReal;
                    wReal = wReal * wRealStep - wImag * wImagStep;
                    wImag = wTemp * wImagStep + wImag * wRealStep;
                }
            }
        }
    }
}
