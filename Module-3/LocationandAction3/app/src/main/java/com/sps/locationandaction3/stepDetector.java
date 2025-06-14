// File: StepDetector.java
package com.sps.locationandaction3;

public interface stepDetector {
    float computeMagnitude(float x, float y, float z);
    void addToBuffer(float magnitude);
    boolean isStep(long now, long lastStepTimestamp);
    void reset();
    double getLastStdDev();
    void setSamplingRate(double rate);
}
