package com.mythicmc.sandboxmc.particle;

import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

/**
 * The rendering pattern of an effect. {@link ParticleEmitter} owns the geometry; {@link Kind} says how: TRAIL (soft
 * puff), SPREAD (one packet the client scatters), GEOMETRIC (single particles at computed offsets, animated by tick).
 */
public enum ParticleShape {

    POINT(Strings.text("particle.particle-shape.point.name"), "minecraft:white_dye",
            Strings.text("particle.particle-shape.point.description"), Kind.SPREAD),
    TRAIL(Strings.text("particle.particle-shape.trail.name"), "minecraft:feather",
            Strings.text("particle.particle-shape.trail.description"), Kind.TRAIL),
    BURST(Strings.text("particle.particle-shape.burst.name"), "minecraft:firework_star",
            Strings.text("particle.particle-shape.burst.description"), Kind.SPREAD),
    FOUNTAIN(Strings.text("particle.particle-shape.fountain.name"), "minecraft:heart_of_the_sea",
            Strings.text("particle.particle-shape.fountain.description"), Kind.SPREAD),
    CIRCLE(Strings.text("particle.particle-shape.circle.name"), "minecraft:end_crystal",
            Strings.text("particle.particle-shape.circle.description"), Kind.GEOMETRIC),
    HALO(Strings.text("particle.particle-shape.halo.name"), "minecraft:gold_ingot",
            Strings.text("particle.particle-shape.halo.description"), Kind.GEOMETRIC),
    HEART(Strings.text("particle.particle-shape.heart.name"), "minecraft:poppy",
            Strings.text("particle.particle-shape.heart.description"), Kind.GEOMETRIC),
    HELIX(Strings.text("particle.particle-shape.helix.name"), "minecraft:vine",
            Strings.text("particle.particle-shape.helix.description"), Kind.GEOMETRIC),
    DOUBLE_HELIX(Strings.text("particle.particle-shape.double-helix.name"), "minecraft:twisting_vines",
            Strings.text("particle.particle-shape.double-helix.description"), Kind.GEOMETRIC),
    SPIRAL(Strings.text("particle.particle-shape.spiral.name"), "minecraft:nautilus_shell",
            Strings.text("particle.particle-shape.spiral.description"), Kind.GEOMETRIC),
    SPHERE(Strings.text("particle.particle-shape.sphere.name"), "minecraft:slime_ball",
            Strings.text("particle.particle-shape.sphere.description"), Kind.GEOMETRIC),
    WINGS(Strings.text("particle.particle-shape.wings.name"), "minecraft:elytra",
            Strings.text("particle.particle-shape.wings.description"), Kind.GEOMETRIC),
    VORTEX(Strings.text("particle.particle-shape.vortex.name"), "minecraft:conduit",
            Strings.text("particle.particle-shape.vortex.description"), Kind.GEOMETRIC),
    STAR(Strings.text("particle.particle-shape.star.name"), "minecraft:nether_star",
            Strings.text("particle.particle-shape.star.description"), Kind.GEOMETRIC),
    PILLAR(Strings.text("particle.particle-shape.pillar.name"), "minecraft:bamboo",
            Strings.text("particle.particle-shape.pillar.description"), Kind.GEOMETRIC),
    ORBIT(Strings.text("particle.particle-shape.orbit.name"), "minecraft:ender_eye",
            Strings.text("particle.particle-shape.orbit.description"), Kind.GEOMETRIC),
    ATOM(Strings.text("particle.particle-shape.atom.name"), "minecraft:amethyst_shard",
            Strings.text("particle.particle-shape.atom.description"), Kind.GEOMETRIC),
    CUBE(Strings.text("particle.particle-shape.cube.name"), "minecraft:slime_block",
            Strings.text("particle.particle-shape.cube.description"), Kind.GEOMETRIC),
    FLOWER(Strings.text("particle.particle-shape.flower.name"), "minecraft:oxeye_daisy",
            Strings.text("particle.particle-shape.flower.description"), Kind.GEOMETRIC),
    INFINITY(Strings.text("particle.particle-shape.infinity.name"), "minecraft:recovery_compass",
            Strings.text("particle.particle-shape.infinity.description"), Kind.GEOMETRIC),
    CROWN(Strings.text("particle.particle-shape.crown.name"), "minecraft:golden_helmet",
            Strings.text("particle.particle-shape.crown.description"), Kind.GEOMETRIC),
    SNOWFLAKE(Strings.text("particle.particle-shape.snowflake.name"), "minecraft:snowball",
            Strings.text("particle.particle-shape.snowflake.description"), Kind.GEOMETRIC),
    GALAXY(Strings.text("particle.particle-shape.galaxy.name"), "minecraft:echo_shard",
            Strings.text("particle.particle-shape.galaxy.description"), Kind.GEOMETRIC),
    TORUS(Strings.text("particle.particle-shape.torus.name"), "minecraft:sea_lantern",
            Strings.text("particle.particle-shape.torus.description"), Kind.GEOMETRIC),
    WAVE(Strings.text("particle.particle-shape.wave.name"), "minecraft:prismarine_crystals",
            Strings.text("particle.particle-shape.wave.description"), Kind.GEOMETRIC),
    CRESCENT(Strings.text("particle.particle-shape.crescent.name"), "minecraft:clock",
            Strings.text("particle.particle-shape.crescent.description"), Kind.GEOMETRIC);

    public enum Kind { TRAIL, SPREAD, GEOMETRIC }

    private final String displayName;
    private final String iconKey;
    private final String description;
    private final Kind kind;

    ParticleShape(String displayName, String iconKey, String description, Kind kind) {
        this.displayName = displayName;
        this.iconKey = iconKey;
        this.description = description;
        this.kind = kind;
    }

    public String displayName() {
        return displayName;
    }

    public String description() {
        return description;
    }

    public Kind kind() {
        return kind;
    }

    public Material icon() {
        Material material = Material.fromKey(iconKey);
        return material != null ? material : Material.FIREWORK_STAR;
    }

    public static ParticleShape of(String name) {
        if (name == null) {
            return TRAIL;
        }
        try {
            return valueOf(name);
        } catch (IllegalArgumentException e) {
            return TRAIL;
        }
    }
}
