package com.mythicmc.sandboxmc.recipe;

import net.minestom.server.item.Material;
import java.util.Map;

/** Vanilla FuelValues at a 200-tick furnace base unit. */
final class FurnaceFuels {
    private FurnaceFuels() {}
    private static final Map<String, Integer> TAGS = Map.ofEntries(
            Map.entry("logs", 300), Map.entry("bamboo_blocks", 300), Map.entry("planks", 300),
            Map.entry("wooden_stairs", 300), Map.entry("wooden_slabs", 150), Map.entry("wooden_trapdoors", 300),
            Map.entry("wooden_pressure_plates", 300), Map.entry("wooden_shelves", 300), Map.entry("wooden_fences", 300),
            Map.entry("fence_gates", 300), Map.entry("banners", 300), Map.entry("signs", 200), Map.entry("hanging_signs", 800),
            Map.entry("wooden_doors", 200), Map.entry("boats", 1200), Map.entry("wool", 100),
            Map.entry("wooden_buttons", 100), Map.entry("saplings", 100), Map.entry("wool_carpets", 67));
    static int ticks(VanillaRecipes recipes, Material material) {
        if (recipes.tagged(material, "non_flammable_wood")) return 0;
        int ticks = switch (material.key().value()) {
            case "lava_bucket" -> 20000;
            case "coal_block" -> 16000;
            case "blaze_rod" -> 2400;
            case "coal", "charcoal" -> 1600;
            case "dried_kelp_block" -> 4001;
            case "bamboo", "scaffolding" -> 50;
            case "stick", "bowl", "dead_bush", "short_dry_grass", "tall_dry_grass", "azalea", "flowering_azalea", "leaf_litter" -> 100;
            case "bamboo_mosaic_slab" -> 150;
            case "wooden_shovel", "wooden_sword", "wooden_spear", "wooden_hoe", "wooden_axe", "wooden_pickaxe" -> 200;
            case "bamboo_mosaic", "bamboo_mosaic_stairs", "note_block", "bookshelf", "chiseled_bookshelf", "lectern", "jukebox",
                    "chest", "trapped_chest", "crafting_table", "daylight_detector", "bow", "fishing_rod", "ladder", "crossbow",
                    "loom", "barrel", "cartography_table", "fletching_table", "smithing_table", "composter", "mangrove_roots" -> 300;
            default -> 0;
        };
        for (var entry : TAGS.entrySet()) if (recipes.tagged(material, entry.getKey())) ticks = entry.getValue();
        return ticks;
    }
}
