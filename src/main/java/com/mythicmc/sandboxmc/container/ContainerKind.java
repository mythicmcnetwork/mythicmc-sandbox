package com.mythicmc.sandboxmc.container;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.minestom.server.instance.block.Block;
import net.minestom.server.inventory.InventoryType;

/**
 * Maps a placed block to its container inventory type, vanilla title and open/close sounds; {@link #typeOf} returns null for non-containers. Each chest half is stored as its own 27 slots; {@link Containers} opens a matching pair as one double chest. Furnaces, smokers and blast furnaces cook through {@code recipe.Furnaces}; brewing stands are absent until they have logic, and ender chests are a separate feature.
 */
public final class ContainerKind {

    private ContainerKind() {
    }

    public static InventoryType typeOf(Block block) {
        if (block == null) {
            return null;
        }
        String id = id(block);
        return switch (id) {
            case "chest", "trapped_chest", "barrel" -> InventoryType.CHEST_3_ROW;
            case "hopper" -> InventoryType.HOPPER;
            case "dispenser", "dropper" -> InventoryType.WINDOW_3X3;
            case "furnace" -> InventoryType.FURNACE;
            case "blast_furnace" -> InventoryType.BLAST_FURNACE;
            case "smoker" -> InventoryType.SMOKER;
            // Brewing stand is absent: a GUI with no logic behind it.
            default -> {
                if (id.endsWith("shulker_box")) {
                    yield InventoryType.SHULKER_BOX;
                }
                if (id.endsWith("copper_chest")) {
                    yield InventoryType.CHEST_3_ROW;
                }
                yield null;
            }
        };
    }

    /**
     * Translatable vanilla title (plain, unstyled) so an opened container looks like a normal one.
     */
    public static Component vanillaTitle(Block block) {
        String id = id(block);
        String key = switch (id) {
            case "barrel" -> "container.barrel";
            case "hopper" -> "container.hopper";
            case "dispenser" -> "container.dispenser";
            case "dropper" -> "container.dropper";
            case "furnace" -> "container.furnace";
            case "blast_furnace" -> "container.blast_furnace";
            case "smoker" -> "container.smoker";
            // Copper chests fall through to "container.chest" on purpose: vanilla titles them "Chest".
            default -> id.endsWith("shulker_box") ? "container.shulkerBox" : "container.chest";
        };
        return Component.translatable(key);
    }

    public static Sound openSound(Block block) {
        String key = openSoundKey(id(block));
        return key == null ? null : Sound.sound(Key.key(key), Sound.Source.BLOCK, 0.5f, 1.0f);
    }

    public static Sound closeSound(Block block) {
        String key = openSoundKey(id(block));
        return key == null ? null : Sound.sound(Key.key(key.replace(".open", ".close")), Sound.Source.BLOCK, 0.5f, 1.0f);
    }

    public static boolean hasLid(Block block) {
        String id = id(block);
        return id.equals("chest") || id.equals("trapped_chest") || id.endsWith("copper_chest");
    }

    // Open-sound key, or null for silent types (hopper, dispenser, dropper). Close keys swap the suffix.
    private static String openSoundKey(String id) {
        if (id.equals("chest") || id.equals("trapped_chest")) {
            return "minecraft:block.chest.open";
        }
        if (id.endsWith("copper_chest")) {
            if (id.contains("weathered")) {
                return "minecraft:block.copper_chest_weathered.open";
            }
            if (id.contains("oxidized")) {
                return "minecraft:block.copper_chest_oxidized.open";
            }
            return "minecraft:block.copper_chest.open";
        }
        if (id.equals("barrel")) {
            return "minecraft:block.barrel.open";
        }
        if (id.endsWith("shulker_box")) {
            return "minecraft:block.shulker_box.open";
        }
        return null;
    }

    private static String id(Block block) {
        String name = block.name();
        int colon = name.indexOf(':');
        return colon < 0 ? name : name.substring(colon + 1);
    }
}
