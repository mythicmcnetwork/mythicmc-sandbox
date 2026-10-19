package com.mythicmc.sandboxmc.sound;

import net.minestom.server.item.Material;

import java.util.Map;

/**
 * Maps a sound key to an inventory item for note tiles: note-block instruments wear the block that produces them in
 * vanilla, anything else falls back to a note block (jukebox for music).
 */
public final class SoundIcons {

    private static final Material FALLBACK = Material.NOTE_BLOCK;
    private static final Material MUSIC = Material.JUKEBOX;

    private static final Map<String, String> INSTRUMENTS = Map.ofEntries(
            Map.entry("harp", "minecraft:note_block"),
            Map.entry("bass", "minecraft:oak_planks"),
            Map.entry("basedrum", "minecraft:stone"),
            Map.entry("snare", "minecraft:sand"),
            Map.entry("hat", "minecraft:glass"),
            Map.entry("bell", "minecraft:gold_block"),
            Map.entry("chime", "minecraft:packed_ice"),
            Map.entry("flute", "minecraft:clay"),
            Map.entry("guitar", "minecraft:white_wool"),
            Map.entry("xylophone", "minecraft:bone_block"),
            Map.entry("iron_xylophone", "minecraft:iron_block"),
            Map.entry("cow_bell", "minecraft:soul_sand"),
            Map.entry("didgeridoo", "minecraft:pumpkin"),
            Map.entry("bit", "minecraft:emerald_block"),
            Map.entry("banjo", "minecraft:hay_block"),
            Map.entry("pling", "minecraft:glowstone"));

    private SoundIcons() {
    }

    public static Material iconFor(String key) {
        if (key == null || key.isBlank()) {
            return FALLBACK;
        }
        int colon = key.indexOf(':');
        String path = colon >= 0 ? key.substring(colon + 1) : key;

        int noteAt = path.indexOf("note_block.");
        if (noteAt >= 0) {
            String instrument = path.substring(noteAt + "note_block.".length());
            String iconKey = INSTRUMENTS.get(instrument);
            if (iconKey != null) {
                Material mapped = Material.fromKey(iconKey);
                if (mapped != null) {
                    return mapped;
                }
            }
            return FALLBACK;
        }
        if (path.contains("music") || path.contains("record")) {
            return MUSIC;
        }
        if (path.contains("bell")) {
            Material bell = Material.fromKey("minecraft:bell");
            return bell != null ? bell : FALLBACK;
        }
        return FALLBACK;
    }
}
