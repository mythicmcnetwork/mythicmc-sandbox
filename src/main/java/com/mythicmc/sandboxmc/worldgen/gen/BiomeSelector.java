package com.mythicmc.sandboxmc.worldgen.gen;

import java.util.List;

/**
 * A Range contributes 0 inside and the squared gap to its nearest edge otherwise, plus offset squared as a bias
 * (vanilla's nearest-point rule). An empty biome list returns a hardcoded fallback so a column always resolves.
 */
public final class BiomeSelector {

    private BiomeSelector() {
    }

    public record Sample(double temperature, double humidity, double continentalness,
                         double erosion, double weirdness, double depth) {
    }

    public static CustomBiome select(List<CustomBiome> biomes, Sample sample) {
        if (biomes == null || biomes.isEmpty()) {
            return CustomBiome.defaultPlains();
        }
        CustomBiome best = null;
        double bestDistance = Double.MAX_VALUE;
        for (CustomBiome biome : biomes) {
            if (biome == null) {
                continue;
            }
            double distance = squaredDistance(biome.climate, sample);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = biome;
            }
        }
        return best == null ? CustomBiome.defaultPlains() : best;
    }

    public static double squaredDistance(ClimatePoint point, Sample s) {
        if (point == null) {
            return Double.MAX_VALUE;
        }
        double total = 0.0;
        total += sq(point.temperature.distanceTo(s.temperature()));
        total += sq(point.humidity.distanceTo(s.humidity()));
        total += sq(point.continentalness.distanceTo(s.continentalness()));
        total += sq(point.erosion.distanceTo(s.erosion()));
        total += sq(point.weirdness.distanceTo(s.weirdness()));
        total += sq(point.depth.distanceTo(s.depth()));
        total += sq(point.offset);
        return total;
    }

    private static double sq(double v) {
        return v * v;
    }
}
