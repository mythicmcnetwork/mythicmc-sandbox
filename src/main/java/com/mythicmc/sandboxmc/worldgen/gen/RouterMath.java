package com.mythicmc.sandboxmc.worldgen.gen;

public final class RouterMath {

    private RouterMath() {
    }

    public static double clamp(double v, double lo, double hi) {
        if (v < lo) {
            return lo;
        }
        return v > hi ? hi : v;
    }

    public static double add(double a, double b) {
        return a + b;
    }

    public static double mul(double a, double b) {
        return a * b;
    }

    /** The weirdness term uses the absolute value, so it always lifts. */
    public static double height(double baseY, double splineContinent,
                                double erosion, double erosionInfluence,
                                double weirdness, double weirdnessJaggedness,
                                double detail, double detailAmplitude) {
        return baseY
                + splineContinent
                + erosionInfluence * erosion
                + weirdnessJaggedness * Math.abs(weirdness)
                + detailAmplitude * detail;
    }
}
