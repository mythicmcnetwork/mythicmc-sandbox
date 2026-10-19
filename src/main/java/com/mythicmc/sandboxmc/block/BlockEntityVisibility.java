package com.mythicmc.sandboxmc.block;

import net.kyori.adventure.key.Key;
import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockHandler;
import net.minestom.server.instance.block.BlockManager;

import java.util.ArrayList;
import java.util.List;

/** Gives every block-entity block a handler. Without one the client draws nothing for it after a chunk reload. */
public final class BlockEntityVisibility {

    private static final List<Block> COVERED = new ArrayList<>();

    private BlockEntityVisibility() {
    }

    static List<Block> covered() {
        return List.copyOf(COVERED);
    }

    public static void register() {
        BlockManager blocks = MinecraftServer.getBlockManager();
        for (Block block : Block.values()) {
            if (!block.registry().isBlockEntity() || block.registry().blockEntityType() == null) {
                continue;
            }
            if (blocks.getHandler(block.key().asString()) != null) {
                continue;
            }
            Key entityId = block.registry().blockEntityType().key();
            BlockHandler owner = blocks.getHandler(entityId.asString());
            if (owner != null) {
                // Reuse the owner's handler for this id so its persisted state (banner patterns, head textures) is
                // kept.
                blocks.registerHandler(block.key(), () -> owner);
            } else {
                // Report the shared block-entity id, not the block key, so every variant saves and reloads through one
                // registration.
                blocks.registerHandler(block.key(), () -> new BlockEntityDisplay(entityId));
                blocks.registerHandler(entityId, () -> new BlockEntityDisplay(entityId));
            }
            COVERED.add(block);
        }
    }

    /** Holds no state; it only makes the server tell the client a block-entity exists. */
    private record BlockEntityDisplay(Key key) implements BlockHandler {
        @Override
        public Key getKey() {
            return key;
        }
    }
}
