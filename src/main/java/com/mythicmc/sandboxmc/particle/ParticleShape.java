package com.mythicmc.sandboxmc.particle;

import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.Locale;

/**
 * The rendering pattern of an effect. {@link ParticleEmitter} owns the geometry; {@link Kind} says how: TRAIL (soft
 * puff), SPREAD (one packet the client scatters), GEOMETRIC (single particles at computed offsets, animated by tick).
 */
public enum ParticleShape {

    POINT("minecraft:white_dye", Kind.SPREAD),
    TRAIL("minecraft:feather", Kind.TRAIL),
    BURST("minecraft:firework_star", Kind.SPREAD),
    FOUNTAIN("minecraft:heart_of_the_sea", Kind.SPREAD),
    CIRCLE("minecraft:end_crystal", Kind.GEOMETRIC),
    HALO("minecraft:gold_ingot", Kind.GEOMETRIC),
    HEART("minecraft:poppy", Kind.GEOMETRIC),
    HELIX("minecraft:vine", Kind.GEOMETRIC),
    DOUBLE_HELIX("minecraft:twisting_vines", Kind.GEOMETRIC),
    SPIRAL("minecraft:nautilus_shell", Kind.GEOMETRIC),
    SPHERE("minecraft:slime_ball", Kind.GEOMETRIC),
    WINGS("minecraft:elytra", Kind.GEOMETRIC),
    VORTEX("minecraft:conduit", Kind.GEOMETRIC),
    STAR("minecraft:nether_star", Kind.GEOMETRIC),
    PILLAR("minecraft:bamboo", Kind.GEOMETRIC),
    ORBIT("minecraft:ender_eye", Kind.GEOMETRIC),
    ATOM("minecraft:amethyst_shard", Kind.GEOMETRIC),
    CUBE("minecraft:slime_block", Kind.GEOMETRIC),
    FLOWER("minecraft:oxeye_daisy", Kind.GEOMETRIC),
    INFINITY("minecraft:recovery_compass", Kind.GEOMETRIC),
    CROWN("minecraft:golden_helmet", Kind.GEOMETRIC),
    SNOWFLAKE("minecraft:snowball", Kind.GEOMETRIC),
    GALAXY("minecraft:echo_shard", Kind.GEOMETRIC),
    TORUS("minecraft:sea_lantern", Kind.GEOMETRIC),
    WAVE("minecraft:prismarine_crystals", Kind.GEOMETRIC),
    CRESCENT("minecraft:clock", Kind.GEOMETRIC);

    public enum Kind { TRAIL, SPREAD, GEOMETRIC }

    private final String iconKey;
    private final Kind kind;

    ParticleShape(String iconKey, Kind kind) {
        this.iconKey = iconKey;
        this.kind = kind;
    }

    private String text(String field) {
        return Strings.text("particle.particle-shape." + name().toLowerCase(Locale.ROOT).replace('_', '-') + "." + field);
    }

    public String displayName() {
        return text("name");
    }

    public String description() {
        return text("description");
    }

    public Kind kind() {
        return kind;
    }

    public Material icon() {
        Material material = Material.fromKey(iconKey);
        return material != null ? material : Material.FIREWORK_STAR;
    }

    /** Unknown or missing names (old saves, engine params) read as TRAIL. */
    public static ParticleShape of(String name) {
        for (ParticleShape shape : values()) {
            if (shape.name().equals(name)) {
                return shape;
            }
        }
        return TRAIL;
    }
}
