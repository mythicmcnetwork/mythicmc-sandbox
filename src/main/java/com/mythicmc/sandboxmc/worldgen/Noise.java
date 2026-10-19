package com.mythicmc.sandboxmc.worldgen;

import java.util.Random;

/**
 * Deterministic: a chunk must regenerate identically and a reseed must re-scatter the same terrain. The permutation
 * table is shuffled by a Random seeded from the world seed.
 */
public final class Noise {

    private final int[] perm = new int[512];

    public Noise(long seed) {
        int[] p = new int[256];
        for (int i = 0; i < 256; i++) {
            p[i] = i;
        }
        Random random = new Random(seed);
        for (int i = 255; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int t = p[i];
            p[i] = p[j];
            p[j] = t;
        }
        for (int i = 0; i < 512; i++) {
            perm[i] = p[i & 255];
        }
    }

    public double noise(double x, double z) {
        int x0 = floor(x);
        int z0 = floor(z);
        int xi = x0 & 255;
        int zi = z0 & 255;
        double xf = x - x0;
        double zf = z - z0;
        double u = fade(xf);
        double v = fade(zf);
        int a = perm[xi] + zi;
        int b = perm[xi + 1] + zi;
        return lerp(v,
                lerp(u, grad(perm[a], xf, zf), grad(perm[b], xf - 1, zf)),
                lerp(u, grad(perm[a + 1], xf, zf - 1), grad(perm[b + 1], xf - 1, zf - 1)));
    }

    public double fbm(double x, double z, int octaves, double lacunarity, double gain) {
        double sum = 0;
        double amplitude = 1;
        double frequency = 1;
        double norm = 0;
        for (int i = 0; i < octaves; i++) {
            sum += amplitude * noise(x * frequency, z * frequency);
            norm += amplitude;
            amplitude *= gain;
            frequency *= lacunarity;
        }
        return norm == 0 ? 0 : sum / norm;
    }

    /** Same as (int) Math.floor for the coordinate range a world spans, without the call. */
    private static int floor(double v) {
        int i = (int) v;
        return v < i ? i - 1 : i;
    }

    private static double fade(double t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    private static double lerp(double t, double a, double b) {
        return a + t * (b - a);
    }

    private static double grad(int hash, double x, double z) {
        int h = hash & 7;
        double u = h < 4 ? x : z;
        double v = h < 4 ? z : x;
        return ((h & 1) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v);
    }
}
