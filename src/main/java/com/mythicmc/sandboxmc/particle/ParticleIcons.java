package com.mythicmc.sandboxmc.particle;

import net.minestom.server.item.Material;
import net.minestom.server.particle.Particle;

import java.util.Map;

/**
 * Maps a Particle to a representative item for the particle browser. First hit wins: dust family (redstone), an item
 * with the same key, the explicit table, then a firework star. A bad key degrades to the fallback.
 */
public final class ParticleIcons {

    private static final Material FALLBACK = Material.fromKey("minecraft:firework_star");
    private static final Material DUST = Material.fromKey("minecraft:redstone");

    /** Particle path (no {@code minecraft:}) -> item key. Several particles share an item. */
    private static final Map<String, String> ICONS = Map.ofEntries(
            Map.entry("ambient_entity_effect", "minecraft:glass_bottle"),
            Map.entry("angry_villager", "minecraft:redstone"),
            Map.entry("ash", "minecraft:gray_dye"),
            Map.entry("block", "minecraft:grass_block"),
            Map.entry("block_crumble", "minecraft:grass_block"),
            Map.entry("block_marker", "minecraft:grass_block"),
            Map.entry("bubble", "minecraft:water_bucket"),
            Map.entry("bubble_column_up", "minecraft:water_bucket"),
            Map.entry("bubble_pop", "minecraft:water_bucket"),
            Map.entry("campfire_cosy_smoke", "minecraft:campfire"),
            Map.entry("campfire_signal_smoke", "minecraft:campfire"),
            Map.entry("cloud", "minecraft:white_wool"),
            Map.entry("copper_fire_flame", "minecraft:copper_block"),
            Map.entry("crimson_spore", "minecraft:crimson_roots"),
            Map.entry("crit", "minecraft:iron_sword"),
            Map.entry("current_down", "minecraft:water_bucket"),
            Map.entry("damage_indicator", "minecraft:diamond_sword"),
            Map.entry("dolphin", "minecraft:prismarine_shard"),
            Map.entry("dripping_dripstone_lava", "minecraft:pointed_dripstone"),
            Map.entry("dripping_dripstone_water", "minecraft:pointed_dripstone"),
            Map.entry("dripping_honey", "minecraft:honey_bottle"),
            Map.entry("dripping_lava", "minecraft:lava_bucket"),
            Map.entry("dripping_obsidian_tear", "minecraft:crying_obsidian"),
            Map.entry("dripping_water", "minecraft:water_bucket"),
            Map.entry("effect", "minecraft:potion"),
            Map.entry("egg_crack", "minecraft:egg"),
            Map.entry("elder_guardian", "minecraft:prismarine_shard"),
            Map.entry("electric_spark", "minecraft:lightning_rod"),
            Map.entry("enchant", "minecraft:enchanting_table"),
            Map.entry("enchanted_hit", "minecraft:diamond_sword"),
            Map.entry("entity_effect", "minecraft:potion"),
            Map.entry("explosion", "minecraft:tnt"),
            Map.entry("explosion_emitter", "minecraft:tnt"),
            Map.entry("falling_dripstone_lava", "minecraft:pointed_dripstone"),
            Map.entry("falling_dripstone_water", "minecraft:pointed_dripstone"),
            Map.entry("falling_dust", "minecraft:sand"),
            Map.entry("falling_honey", "minecraft:honey_bottle"),
            Map.entry("falling_lava", "minecraft:lava_bucket"),
            Map.entry("falling_nectar", "minecraft:honey_bottle"),
            Map.entry("falling_obsidian_tear", "minecraft:crying_obsidian"),
            Map.entry("falling_spore_blossom", "minecraft:spore_blossom"),
            Map.entry("falling_water", "minecraft:water_bucket"),
            Map.entry("firefly", "minecraft:glow_berries"),
            Map.entry("firework", "minecraft:firework_rocket"),
            Map.entry("fishing", "minecraft:fishing_rod"),
            Map.entry("flame", "minecraft:blaze_powder"),
            Map.entry("flash", "minecraft:glowstone_dust"),
            Map.entry("glow", "minecraft:glow_ink_sac"),
            Map.entry("glow_squid_ink", "minecraft:glow_ink_sac"),
            Map.entry("gust", "minecraft:wind_charge"),
            Map.entry("gust_emitter_large", "minecraft:wind_charge"),
            Map.entry("gust_emitter_small", "minecraft:wind_charge"),
            Map.entry("happy_villager", "minecraft:emerald"),
            Map.entry("heart", "minecraft:poppy"),
            Map.entry("infested", "minecraft:cobweb"),
            Map.entry("instant_effect", "minecraft:splash_potion"),
            Map.entry("item", "minecraft:apple"),
            Map.entry("item_cobweb", "minecraft:cobweb"),
            Map.entry("item_slime", "minecraft:slime_ball"),
            Map.entry("item_snowball", "minecraft:snowball"),
            Map.entry("landing_honey", "minecraft:honey_bottle"),
            Map.entry("landing_lava", "minecraft:lava_bucket"),
            Map.entry("landing_obsidian_tear", "minecraft:crying_obsidian"),
            Map.entry("large_smoke", "minecraft:campfire"),
            Map.entry("lava", "minecraft:magma_cream"),
            Map.entry("nautilus", "minecraft:nautilus_shell"),
            Map.entry("note", "minecraft:note_block"),
            Map.entry("ominous_spawning", "minecraft:ominous_bottle"),
            Map.entry("pause_mob_growth", "minecraft:wheat"),
            Map.entry("poof", "minecraft:gunpowder"),
            Map.entry("portal", "minecraft:ender_pearl"),
            Map.entry("raid_omen", "minecraft:ominous_bottle"),
            Map.entry("rain", "minecraft:water_bucket"),
            Map.entry("reset_mob_growth", "minecraft:wheat_seeds"),
            Map.entry("reverse_portal", "minecraft:ender_pearl"),
            Map.entry("scrape", "minecraft:copper_ingot"),
            Map.entry("sculk_charge", "minecraft:sculk"),
            Map.entry("sculk_charge_pop", "minecraft:sculk"),
            Map.entry("sculk_soul", "minecraft:sculk"),
            Map.entry("shriek", "minecraft:sculk_shrieker"),
            Map.entry("small_flame", "minecraft:blaze_powder"),
            Map.entry("small_gust", "minecraft:wind_charge"),
            Map.entry("smoke", "minecraft:campfire"),
            Map.entry("sneeze", "minecraft:bamboo"),
            Map.entry("snowflake", "minecraft:snowball"),
            Map.entry("sonic_boom", "minecraft:echo_shard"),
            Map.entry("soul", "minecraft:soul_sand"),
            Map.entry("soul_fire_flame", "minecraft:soul_campfire"),
            Map.entry("spit", "minecraft:llama_spawn_egg"),
            Map.entry("splash", "minecraft:water_bucket"),
            Map.entry("spore_blossom_air", "minecraft:spore_blossom"),
            Map.entry("squid_ink", "minecraft:ink_sac"),
            Map.entry("sweep_attack", "minecraft:iron_sword"),
            Map.entry("tinted_leaves", "minecraft:oak_leaves"),
            Map.entry("trail", "minecraft:firework_star"),
            Map.entry("trial_omen", "minecraft:ominous_bottle"),
            Map.entry("trial_spawner_detection", "minecraft:trial_spawner"),
            Map.entry("trial_spawner_detection_ominous", "minecraft:trial_spawner"),
            Map.entry("underwater", "minecraft:water_bucket"),
            Map.entry("vault_connection", "minecraft:vault"),
            Map.entry("vibration", "minecraft:sculk_sensor"),
            Map.entry("warped_spore", "minecraft:warped_roots"),
            Map.entry("wax_off", "minecraft:honeycomb"),
            Map.entry("wax_on", "minecraft:honeycomb"),
            Map.entry("white_ash", "minecraft:bone_meal"),
            Map.entry("white_smoke", "minecraft:campfire"),
            Map.entry("witch", "minecraft:potion"));

    private ParticleIcons() {
    }

    public static Material iconFor(Particle particle) {
        return particle == null ? FALLBACK : iconFor(particle.key().asString());
    }

    public static Material iconFor(String key) {
        if (key == null) {
            return FALLBACK;
        }
        int colon = key.indexOf(':');
        String path = colon >= 0 ? key.substring(colon + 1) : key;

        if (path.startsWith("dust")) {
            return DUST;
        }
        Material same = Material.fromKey(key);
        if (same != null) {
            return same;
        }
        String iconKey = ICONS.get(path);
        if (iconKey != null) {
            Material mapped = Material.fromKey(iconKey);
            if (mapped != null) {
                return mapped;
            }
        }
        return FALLBACK;
    }
}
