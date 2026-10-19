package com.mythicmc.sandboxmc.build.support;

import java.util.concurrent.ThreadLocalRandom;

public final class Pitch {
    private final float basePitch;
    private float addRand;

    private Pitch(float basePitch) {
        this.basePitch = basePitch;
    }

    public Pitch addRand(double range) {
        this.addRand = (float) range;
        return this;
    }

    public float compute() {
        if (addRand == 0) {
            return basePitch;
        }
        float sign = Math.signum(addRand);
        return basePitch + sign * ThreadLocalRandom.current().nextFloat(Math.abs(addRand));
    }

    public static Pitch base(double basePitch) {
        return new Pitch((float) basePitch);
    }

    public static Pitch rng(double base, double rng) {
        return Pitch.base(base).addRand(rng);
    }

    public static Pitch range(Number value, Number min, Number max) {
        double increments = (min.doubleValue() / max.doubleValue()) * 1.5;
        double basePitch = 0.5 + value.doubleValue() * increments;
        return new Pitch((float) basePitch);
    }

}
