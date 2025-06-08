package com.sps.locationandaction3;

import static com.sps.locationandaction3.MainActivity.PARTICLE_COUNT;

import android.util.Log;

public class particleTable {

    // Fixed total number of particles (set in constructor)
    private final int totalParticles;

//    private static final double PIXELS_PER_METER = 7.8125; // adjust as needed
    private static final double PIXELS_PER_METER = 35.0; // adjust as needed, 1 meter = 35 pixels in this example

    // Array to hold all particles
    private final Particle[] particles;

    // Random number generator for sampling
    private static final java.util.Random rand = new java.util.Random();

    // Constructor to initialize table with a fixed number of particles
    public particleTable(int totalParticles) {
        this.totalParticles = totalParticles;
        this.particles = new Particle[totalParticles];
        // Initialize empty particles
        for (int i = 0; i < totalParticles; i++) {
            particles[i] = new Particle(i);
        }
    }

    public int getParticleCount() {
        return totalParticles;
    }

    // Inner class to represent each particle
    public static class Particle {
        // maybe redundant, but useful for debugging
        public final int id;
        // In meters, as we start from top left corner of the map
        public double x;
        public double y;
        public double distance;
        public double angle; // in radians
        // double in case we later want to use better weighting, instead of just 1 and 0
        public double weight;

        public Particle(int id) {
            this.id = id;
            this.x = 0;
            this.y = 0;
            this.distance = 0;
            this.angle = 0;
            this.weight = 1.0; // default weight
        }
    }

    // Sample a random number from a normal distribution with given mean and standard deviation
    public static double sampleNormal(double mean, double sigma) {
        double u1 = rand.nextDouble();
        double u2 = rand.nextDouble();
        double z0 = Math.sqrt(-2.0 * Math.log(u1)) * Math.cos(2.0 * Math.PI * u2);
        return mean + sigma * z0;
    }
    // Accessors
    public int getTotalParticles() {
        return totalParticles;
    }

    public Particle[] getParticles() {
        return particles;
    }

    public static void deepCopy(particleTable source, particleTable target) {
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            particleTable.Particle p = source.getParticle(i);
            if (p == null) {
                Log.e("deepCopy", "Null particle at index " + i);
                continue; // or throw a more meaningful error
            }
            target.updateParticle(i, p.x, p.y, p.distance, p.angle, p.weight);
        }
    }

    public Particle getParticle(int index) {
        if (index < 0 || index >= totalParticles) {
            throw new IndexOutOfBoundsException("Invalid particle index: " + index);
        }
        return particles[index];
    }

    public void moveParticles(double newAngle) {
        for (Particle p : particles) {
            double noiseAngle = sampleNormal(newAngle, 0.2); // Add some noise to the angle
            // Calculate new position based on distance and angle
            p.x += p.distance * Math.cos(noiseAngle) * PIXELS_PER_METER;
            p.y += p.distance * Math.sin(noiseAngle) * PIXELS_PER_METER;
            p.angle = noiseAngle; // Update angle to the new angle
        }
    }

    // Update a particle's fields
    // Use Double to allow null values for optional updates
    // table.updateParticle(0, 1.5, null, null, null, 0.8); // update only x and weight
    public void updateParticle(int index, Double x, Double y, Double distance, Double angle, Double weight) {
        if (index < 0 || index >= totalParticles) {
            throw new IndexOutOfBoundsException("Invalid particle index: " + index);
        }
        Particle p = particles[index];
        if (x != null) p.x = x;
        if (y != null) p.y = y;
        if (distance != null) p.distance = distance;
        if (angle != null) p.angle = angle;
        if (weight != null) p.weight = weight;
    }
}