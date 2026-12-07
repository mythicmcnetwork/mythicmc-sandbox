package com.mythicmc.sandboxmc.particle;

import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Built-in particle presets in menu order. Ids are stable (legacy saves may reference them); the persisted form is
 * always a full {@link ParticleSpec} copy.
 */
public final class ParticleCatalog {

    public static final String DEFAULT_ID = "flame";

    private static final Map<String, ParticleEffect> EFFECTS = new LinkedHashMap<>();

    static {
        add("flame", 0xFF7A1A, "minecraft:flame", ParticleShape.TRAIL, 1, 1f, 0, 0, "minecraft:blaze_powder");
        add("inferno", 0xFF4D2A, "minecraft:flame", ParticleShape.HELIX, 18, 1f, 0, 0.5, "minecraft:magma_block");
        add("heart", 0xFF5DA2, "minecraft:heart", ParticleShape.HEART, 14, 1f, 0, 0.7, "minecraft:poppy");
        add("love", 0xFF8FC0, "minecraft:heart", ParticleShape.ORBIT, 4, 1f, 0, 0.8, "minecraft:pink_dye");
        add("soul", 0x3AC8C8, "minecraft:soul", ParticleShape.HELIX, 16, 1f, 0, 0.5, "minecraft:soul_sand");
        add("frost", 0x9FE3FF, "minecraft:snowflake", ParticleShape.CIRCLE, 10, 1f, 0, 0.7, "minecraft:snowball");
        add("arcane", 0xA06BFF, "minecraft:enchant", ParticleShape.VORTEX, 20, 1f, 0, 0.8, "minecraft:enchanting_table");
        add("nature", 0x6EE36E, "minecraft:happy_villager", ParticleShape.HALO, 8, 1f, 0, 0.6, "minecraft:oak_sapling");
        add("void", 0x7A4DFF, "minecraft:portal", ParticleShape.SPHERE, 18, 1f, 0, 0.8, "minecraft:ender_pearl");
        add("sparkle", 0xFFFFFF, "minecraft:firework", ParticleShape.BURST, 10, 1f, 0.05, 0.5, "minecraft:firework_rocket");
        add("blessing", 0xFFD24D, "minecraft:totem_of_undying", ParticleShape.WINGS, 14, 1f, 0, 0.9, "minecraft:totem_of_undying");
        add("glimmer", 0xC8FF7A, "minecraft:glow", ParticleShape.STAR, 12, 1f, 0, 0.7, "minecraft:glow_berries");
        add("cloud", 0xE6ECF5, "minecraft:cloud", ParticleShape.FOUNTAIN, 8, 1f, 0.05, 0.4, "minecraft:white_wool");
        addDust("ruby", 0xE0245E, ParticleShape.SPIRAL, 16, 1f, 0.8, "minecraft:redstone");
        addDust("gold", 0xFCCA56, ParticleShape.HELIX, 16, 1f, 0.5, "minecraft:gold_ingot");
        addDust("emerald", 0x3FD66F, ParticleShape.DOUBLE_HELIX, 18, 1f, 0.5, "minecraft:emerald");
        addDust("amethyst", 0x9B6BFF, ParticleShape.SPHERE, 18, 1.2f, 0.7, "minecraft:amethyst_shard");
    }

    private ParticleCatalog() {
    }

    private static void add(String id, int rgb, String particleKey, ParticleShape shape,
                            int count, float scale, double speed, double radius, String iconKey) {
        ParticleSpec spec = new ParticleSpec(particleKey, shape, count, scale, speed, radius);
        EFFECTS.put(id, new ParticleEffect(id, name(id), rgb, Material.fromKey(iconKey), spec));
    }

    private static void addDust(String id, int rgb, ParticleShape shape,
                                int count, float scale, double radius, String iconKey) {
        EFFECTS.put(id, new ParticleEffect(id, name(id), rgb, Material.fromKey(iconKey),
                ParticleSpec.dust(rgb, shape, count, scale, radius)));
    }

    private static String name(String id) {
        return Strings.text("particle.particle-catalog." + id + ".name");
    }

    public static ParticleEffect effect(String id) {
        return EFFECTS.get(id);
    }

    public static ParticleSpec spec(String id) {
        return EFFECTS.getOrDefault(id, EFFECTS.get(DEFAULT_ID)).spec().copy();
    }

    public static Collection<ParticleEffect> effects() {
        return EFFECTS.values();
    }
}
