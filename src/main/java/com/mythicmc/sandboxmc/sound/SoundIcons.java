package com.mythicmc.sandboxmc.sound;

import net.minestom.server.item.Material;

import java.util.Map;

/**
 * Maps a sound key to a tile item: note-block instruments wear the block that produces them in vanilla, music a
 * jukebox, bells a bell, anything else a note block.
 */
public final class SoundIcons {

    private static final Map<String, Material> INSTRUMENTS = Map.ofEntries(
            Map.entry("harp", Material.NOTE_BLOCK),
            Map.entry("bass", Material.OAK_PLANKS),
            Map.entry("basedrum", Material.STONE),
            Map.entry("snare", Material.SAND),
            Map.entry("hat", Material.GLASS),
            Map.entry("bell", Material.GOLD_BLOCK),
            Map.entry("chime", Material.PACKED_ICE),
            Map.entry("flute", Material.CLAY),
            Map.entry("guitar", Material.WHITE_WOOL),
            Map.entry("xylophone", Material.BONE_BLOCK),
            Map.entry("iron_xylophone", Material.IRON_BLOCK),
            Map.entry("cow_bell", Material.SOUL_SAND),
            Map.entry("didgeridoo", Material.PUMPKIN),
            Map.entry("bit", Material.EMERALD_BLOCK),
            Map.entry("banjo", Material.HAY_BLOCK),
            Map.entry("pling", Material.GLOWSTONE));

    private SoundIcons() {
    }

    public static Material iconFor(String key) {
        String path = key == null ? "" : key.substring(key.indexOf(':') + 1);
        int noteAt = path.indexOf("note_block.");
        if (noteAt >= 0) {
            return INSTRUMENTS.getOrDefault(path.substring(noteAt + "note_block.".length()), Material.NOTE_BLOCK);
        }
        return path.contains("music") || path.contains("record") ? Material.JUKEBOX
                : path.contains("bell") ? Material.BELL : Material.NOTE_BLOCK;
    }
}
