package com.mythicmc.sandboxmc.particle;

import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Built-in particle presets in menu order. Ids are stable (legacy saves may reference them); the persisted form is
 * always a full {@link ParticleSpec} copy.
 */
public final class ParticleCatalog {

    public static final String DEFAULT_ID = "flame";

    private static final Map<String, ParticleEffect> EFFECTS = new LinkedHashMap<>();

    static {
        add("flame", Strings.text("particle.particle-catalog.flame.name"), 0xFF7A1A, "minecraft:flame", ParticleShape.TRAIL, 1, 1f, 0, 0, "minecraft:blaze_powder");
        add("inferno", Strings.text("particle.particle-catalog.inferno.name"), 0xFF4D2A, "minecraft:flame", ParticleShape.HELIX, 18, 1f, 0, 0.5, "minecraft:magma_block");
        add("heart", Strings.text("particle.particle-catalog.heart.name"), 0xFF5DA2, "minecraft:heart", ParticleShape.HEART, 14, 1f, 0, 0.7, "minecraft:poppy");
        add("love", Strings.text("particle.particle-catalog.love.name"), 0xFF8FC0, "minecraft:heart", ParticleShape.ORBIT, 4, 1f, 0, 0.8, "minecraft:pink_dye");
        add("soul", Strings.text("particle.particle-catalog.soul.name"), 0x3AC8C8, "minecraft:soul", ParticleShape.HELIX, 16, 1f, 0, 0.5, "minecraft:soul_sand");
        add("frost", Strings.text("particle.particle-catalog.frost.name"), 0x9FE3FF, "minecraft:snowflake", ParticleShape.CIRCLE, 10, 1f, 0, 0.7, "minecraft:snowball");
        add("arcane", Strings.text("particle.particle-catalog.arcane.name"), 0xA06BFF, "minecraft:enchant", ParticleShape.VORTEX, 20, 1f, 0, 0.8, "minecraft:enchanting_table");
        add("nature", Strings.text("particle.particle-catalog.nature.name"), 0x6EE36E, "minecraft:happy_villager", ParticleShape.HALO, 8, 1f, 0, 0.6, "minecraft:oak_sapling");
        add("void", Strings.text("particle.particle-catalog.void.name"), 0x7A4DFF, "minecraft:portal", ParticleShape.SPHERE, 18, 1f, 0, 0.8, "minecraft:ender_pearl");
        add("sparkle", Strings.text("particle.particle-catalog.sparkle.name"), 0xFFFFFF, "minecraft:firework", ParticleShape.BURST, 10, 1f, 0.05, 0.5, "minecraft:firework_rocket");
        add("blessing", Strings.text("particle.particle-catalog.blessing.name"), 0xFFD24D, "minecraft:totem_of_undying", ParticleShape.WINGS, 14, 1f, 0, 0.9, "minecraft:totem_of_undying");
        add("glimmer", Strings.text("particle.particle-catalog.glimmer.name"), 0xC8FF7A, "minecraft:glow", ParticleShape.STAR, 12, 1f, 0, 0.7, "minecraft:glow_berries");
        add("cloud", Strings.text("particle.particle-catalog.cloud.name"), 0xE6ECF5, "minecraft:cloud", ParticleShape.FOUNTAIN, 8, 1f, 0.05, 0.4, "minecraft:white_wool");
        addDust("ruby", Strings.text("particle.particle-catalog.ruby.name"), 0xE0245E, ParticleShape.SPIRAL, 16, 1f, 0.8, "minecraft:redstone");
        addDust("gold", Strings.text("particle.particle-catalog.gold.name"), 0xFCCA56, ParticleShape.HELIX, 16, 1f, 0.5, "minecraft:gold_ingot");
        addDust("emerald", Strings.text("particle.particle-catalog.emerald.name"), 0x3FD66F, ParticleShape.DOUBLE_HELIX, 18, 1f, 0.5, "minecraft:emerald");
        addDust("amethyst", Strings.text("particle.particle-catalog.amethyst.name"), 0x9B6BFF, ParticleShape.SPHERE, 18, 1.2f, 0.7, "minecraft:amethyst_shard");
    }

    private ParticleCatalog() {
    }

    private static void add(String id, String name, int rgb, String particleKey, ParticleShape shape,
                            int count, float scale, double speed, double radius, String iconKey) {
        ParticleSpec spec = new ParticleSpec(particleKey, shape, count, scale, speed, radius);
        EFFECTS.put(id, new ParticleEffect(id, name, rgb, Material.fromKey(iconKey), spec));
    }

    private static void addDust(String id, String name, int rgb, ParticleShape shape,
                                int count, float scale, double radius, String iconKey) {
        EFFECTS.put(id, new ParticleEffect(id, name, rgb, Material.fromKey(iconKey),
                ParticleSpec.dust(rgb, shape, count, scale, radius)));
    }

    public static ParticleEffect effect(String id) {
        return id == null ? null : EFFECTS.get(id);
    }

    public static ParticleEffect effectOr(String id, ParticleEffect fallback) {
        ParticleEffect fx = effect(id);
        return fx != null ? fx : fallback;
    }

    public static ParticleEffect defaultEffect() {
        return EFFECTS.get(DEFAULT_ID);
    }

    public static ParticleSpec spec(String id) {
        ParticleEffect fx = effectOr(id, defaultEffect());
        return fx.spec().copy();
    }

    public static List<String> ids() {
        return List.copyOf(EFFECTS.keySet());
    }

    public static Collection<ParticleEffect> effects() {
        return EFFECTS.values();
    }
}
