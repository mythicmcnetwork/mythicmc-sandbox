package com.mythicmc.sandboxmc.block;

import net.kyori.adventure.key.Key;
import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.block.BlockHandler;
import net.minestom.server.instance.block.BlockManager;

import java.util.List;

/** Keeps container blocks visible after a world reload: the library ships no chest block-entity handler. */
public final class ContainerBlocks {

    // Block key and block-entity id match for these. Coloured shulkers share "minecraft:shulker_box"; furnaces stay so
    // old saves reload.
    private static final List<String> KEYS = List.of(
            "minecraft:chest", "minecraft:trapped_chest", "minecraft:barrel",
            "minecraft:hopper", "minecraft:dispenser", "minecraft:dropper",
            "minecraft:furnace", "minecraft:blast_furnace", "minecraft:smoker",
            "minecraft:shulker_box");

    // Copper chest variants share the "minecraft:chest" block-entity id but placement looks the handler up by block
    // key.
    private static final List<String> COPPER_CHEST_KEYS = List.of(
            "minecraft:copper_chest", "minecraft:exposed_copper_chest",
            "minecraft:weathered_copper_chest", "minecraft:oxidized_copper_chest",
            "minecraft:waxed_copper_chest", "minecraft:waxed_exposed_copper_chest",
            "minecraft:waxed_weathered_copper_chest", "minecraft:waxed_oxidized_copper_chest");

    private ContainerBlocks() {
    }

    public static void register() {
        BlockManager blocks = MinecraftServer.getBlockManager();
        for (String key : KEYS) {
            Key k = Key.key(key);
            blocks.registerHandler(k, () -> new ContainerDisplay(k));
        }
        Key chest = Key.key("minecraft:chest");
        for (String key : COPPER_CHEST_KEYS) {
            blocks.registerHandler(Key.key(key), () -> new ContainerDisplay(chest));
        }
    }

    private record ContainerDisplay(Key key) implements BlockHandler {
        @Override
        public Key getKey() {
            return key;
        }
    }
}
