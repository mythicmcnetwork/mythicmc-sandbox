package com.mythicmc.sandboxmc.worldgen.gen;

public final class NoiseLayer {

    public double frequency = 1.0 / 256.0;
    public int octaves = 4;
    public double lacunarity = 2.0;
    public double persistence = 0.5;
    public double amplitude = 1.0;
    public int seedOffset = 0;

    public NoiseLayer() {
    }

    public NoiseLayer(double frequency, int octaves, double lacunarity, double persistence,
                      double amplitude, int seedOffset) {
        this.frequency = frequency;
        this.octaves = octaves;
        this.lacunarity = lacunarity;
        this.persistence = persistence;
        this.amplitude = amplitude;
        this.seedOffset = seedOffset;
    }

    public NoiseLayer copy() {
        return new NoiseLayer(frequency, octaves, lacunarity, persistence, amplitude, seedOffset);
    }
}
