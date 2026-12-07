package com.mythicmc.sandboxmc.particle;

import net.minestom.server.item.Material;
import net.minestom.server.particle.Particle;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * A representative item for a particle in the browser. First hit wins: the dust family (redstone), an item with
 * the same key, the table, then a firework star.
 */
public final class ParticleIcons {

    /** Particle path (no {@code minecraft:}) to item. */
    private static final Map<String, Material> ICONS = Stream.of(
            group("apple", "item"),
            group("bamboo", "sneeze"),
            group("blaze_powder", "flame", "small_flame"),
            group("bone_meal", "white_ash"),
            group("campfire", "campfire_cosy_smoke", "campfire_signal_smoke", "large_smoke", "smoke", "white_smoke"),
            group("cobweb", "infested", "item_cobweb"),
            group("copper_block", "copper_fire_flame"),
            group("copper_ingot", "scrape"),
            group("crimson_roots", "crimson_spore"),
            group("crying_obsidian", "dripping_obsidian_tear", "falling_obsidian_tear", "landing_obsidian_tear"),
            group("diamond_sword", "damage_indicator", "enchanted_hit"),
            group("echo_shard", "sonic_boom"),
            group("egg", "egg_crack"),
            group("emerald", "happy_villager"),
            group("enchanting_table", "enchant"),
            group("ender_pearl", "portal", "reverse_portal"),
            group("firework_rocket", "firework"),
            group("firework_star", "trail"),
            group("fishing_rod", "fishing"),
            group("glass_bottle", "ambient_entity_effect"),
            group("glow_berries", "firefly"),
            group("glow_ink_sac", "glow", "glow_squid_ink"),
            group("glowstone_dust", "flash"),
            group("grass_block", "block", "block_crumble", "block_marker"),
            group("gray_dye", "ash"),
            group("gunpowder", "poof"),
            group("honey_bottle", "dripping_honey", "falling_honey", "falling_nectar", "landing_honey"),
            group("honeycomb", "wax_off", "wax_on"),
            group("ink_sac", "squid_ink"),
            group("iron_sword", "crit", "sweep_attack"),
            group("lava_bucket", "dripping_lava", "falling_lava", "landing_lava"),
            group("lightning_rod", "electric_spark"),
            group("llama_spawn_egg", "spit"),
            group("magma_cream", "lava"),
            group("nautilus_shell", "nautilus"),
            group("note_block", "note"),
            group("oak_leaves", "tinted_leaves"),
            group("ominous_bottle", "ominous_spawning", "raid_omen", "trial_omen"),
            group("pointed_dripstone", "dripping_dripstone_lava", "dripping_dripstone_water", "falling_dripstone_lava", "falling_dripstone_water"),
            group("poppy", "heart"),
            group("potion", "effect", "entity_effect", "witch"),
            group("prismarine_shard", "dolphin", "elder_guardian"),
            group("redstone", "angry_villager"),
            group("sand", "falling_dust"),
            group("sculk", "sculk_charge", "sculk_charge_pop", "sculk_soul"),
            group("sculk_sensor", "vibration"),
            group("sculk_shrieker", "shriek"),
            group("slime_ball", "item_slime"),
            group("snowball", "item_snowball", "snowflake"),
            group("soul_campfire", "soul_fire_flame"),
            group("soul_sand", "soul"),
            group("splash_potion", "instant_effect"),
            group("spore_blossom", "falling_spore_blossom", "spore_blossom_air"),
            group("tnt", "explosion", "explosion_emitter"),
            group("trial_spawner", "trial_spawner_detection", "trial_spawner_detection_ominous"),
            group("vault", "vault_connection"),
            group("warped_roots", "warped_spore"),
            group("water_bucket", "bubble", "bubble_column_up", "bubble_pop", "current_down", "dripping_water", "falling_water", "rain", "splash", "underwater"),
            group("wheat", "pause_mob_growth"),
            group("wheat_seeds", "reset_mob_growth"),
            group("white_wool", "cloud"),
            group("wind_charge", "gust", "gust_emitter_large", "gust_emitter_small", "small_gust"))
            .flatMap(entry -> entry).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

    private ParticleIcons() {
    }

    private static Stream<Map.Entry<String, Material>> group(String item, String... particles) {
        Material material = Material.fromKey("minecraft:" + item);
        return Arrays.stream(particles).map(particle -> Map.entry(particle, material));
    }

    public static Material iconFor(Particle particle) {
        return iconFor(particle.key().asString());
    }

    public static Material iconFor(String key) {
        String path = key.substring(key.indexOf(':') + 1);
        if (path.startsWith("dust")) {
            return Material.REDSTONE;
        }
        Material same = Material.fromKey(key);
        return same != null ? same : ICONS.getOrDefault(path, Material.FIREWORK_STAR);
    }
}
