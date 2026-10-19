package com.mythicmc.sandboxmc.particle;

import net.minestom.server.coordinate.Pos;

/**
 * One world-anchored ambient particle: a {@link ParticleSpec} pinned to a point in a house and re-emitted on a cycle.
 * Plain mutable fields for Gson.
 */
public final class AmbientNode {

    public ParticleSpec spec = new ParticleSpec();
    public double x;
    public double y;
    public double z;
    /** Seconds between shows; 0 re-emits every ambient cycle. */
    public int intervalSeconds = 0;

    public AmbientNode() {
    }

    public AmbientNode(ParticleSpec spec, double x, double y, double z) {
        this(spec, x, y, z, 0);
    }

    public AmbientNode(ParticleSpec spec, double x, double y, double z, int intervalSeconds) {
        this.spec = spec;
        this.x = x;
        this.y = y;
        this.z = z;
        this.intervalSeconds = intervalSeconds;
    }

    public Pos pos() {
        return new Pos(x, y, z);
    }
}
