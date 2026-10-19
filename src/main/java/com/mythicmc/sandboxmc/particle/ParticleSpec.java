package com.mythicmc.sandboxmc.particle;

import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.particle.Particle;

/**
 * A self-contained particle effect: particle key, {@link ParticleShape}, optional dust colour and size knobs. Stored
 * inline on trails and auras so it never depends on a catalog lookup. Holds only the key string (Particle is not
 * serializable) so Gson round-trips it; {@link #toParticle()} resolves it.
 */
public final class ParticleSpec {

    // The Particle Studio limits. Specs also arrive from saved data and engine params, so the emitter re-applies them:
    // one particle packet with a huge count or speed crashes every client that sees it.
    public static final int MAX_COUNT = 200;
    public static final float MAX_SCALE = 5f;
    public static final double MAX_SPEED = 2;
    public static final double MAX_RADIUS = 5;

    public String particle = "minecraft:flame";
    public String shape = ParticleShape.TRAIL.name();
    public boolean colored = false;
    public int color = 0xFFFFFF;
    public int count = 12;
    public float scale = 1.0f;
    public double speed = 0.0;
    public double radius = 0.6;

    public ParticleSpec() {
    }

    public ParticleSpec(String particle, ParticleShape shape, int count, float scale, double speed, double radius) {
        this.particle = particle;
        this.shape = shape.name();
        this.count = count;
        this.scale = scale;
        this.speed = speed;
        this.radius = radius;
    }

    public static ParticleSpec dust(int rgb, ParticleShape shape, int count, float scale, double radius) {
        ParticleSpec spec = new ParticleSpec("minecraft:dust", shape, count, scale, 0, radius);
        spec.colored = true;
        spec.color = rgb;
        return spec;
    }

    public ParticleShape shapeEnum() {
        return ParticleShape.of(shape);
    }

    public boolean colorable() {
        Particle p = Particle.fromKey(particle);
        return p instanceof Particle.Dust;
    }

    public Particle toParticle() {
        Particle p = Particle.fromKey(particle);
        if (p == null) {
            p = Particle.FLAME;
        }
        if (colored && p instanceof Particle.Dust dust) {
            return dust.withColor(TextColor.color(color)).withScale(scale);
        }
        return p;
    }

    /** A copy inside the Particle Studio limits. */
    public ParticleSpec bounded() {
        ParticleSpec c = copy();
        c.count = Math.clamp(count, 1, MAX_COUNT);
        c.scale = Float.isFinite(scale) ? Math.clamp(scale, 0.01f, MAX_SCALE) : 1.0f;
        c.speed = Double.isFinite(speed) ? Math.clamp(speed, 0, MAX_SPEED) : 0;
        c.radius = Double.isFinite(radius) ? Math.clamp(radius, 0, MAX_RADIUS) : 0.6;
        return c;
    }

    public ParticleSpec copy() {
        ParticleSpec c = new ParticleSpec();
        c.particle = particle;
        c.shape = shape;
        c.colored = colored;
        c.color = color;
        c.count = count;
        c.scale = scale;
        c.speed = speed;
        c.radius = radius;
        return c;
    }
}
