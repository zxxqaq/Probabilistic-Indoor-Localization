package com.sps.locationandaction3;

public class particleTable {

    // Fixed total number of particles (set in constructor)
    private final int totalParticles;

    // Array to hold all particles
    private final Particle[] particles;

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
        public double angle;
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

    // Accessors
    public int getTotalParticles() {
        return totalParticles;
    }

    public Particle[] getParticles() {
        return particles;
    }

    public Particle getParticle(int index) {
        if (index < 0 || index >= totalParticles) {
            throw new IndexOutOfBoundsException("Invalid particle index: " + index);
        }
        return particles[index];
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