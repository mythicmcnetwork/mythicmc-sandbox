package com.mythicmc.sandboxmc.worldgen.gen;

/**
 * A full range matches anything, so all-default ranges make a catch-all biome. offset is vanilla's depth offset, a
 * bias.
 */
public final class ClimatePoint {

    public static final class Range {
        public double min = -2.0;
        public double max = 2.0;

        public Range() {
        }

        public Range(double min, double max) {
            this.min = min;
            this.max = max;
        }

        public static Range full() {
            return new Range(-2.0, 2.0);
        }

        public double distanceTo(double v) {
            if (v < min) {
                return min - v;
            }
            if (v > max) {
                return v - max;
            }
            return 0.0;
        }
    }

    public Range temperature = Range.full();
    public Range humidity = Range.full();
    public Range continentalness = Range.full();
    public Range erosion = Range.full();
    public Range weirdness = Range.full();
    public Range depth = Range.full();
    public double offset = 0.0;
}
