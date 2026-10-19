package com.mythicmc.sandboxmc.build.blocks;

import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockHandler;

/** Stand-in for Kloon's KloonPlacementRules: only {@link #injectHandler(Block)} is needed, backed by blocksandstuff's handlers. */
public final class KloonPlacementRules {
    private KloonPlacementRules() {
    }

    /** Re-attaches the tile-entity handler to a tinkered block; returns it unchanged if it has one or none is registered. */
    public static Block injectHandler(Block block) {
        if (block.handler() != null) {
            return block;
        }
        BlockHandler handler = MinecraftServer.getBlockManager().getHandler(block.name());
        if (handler == null) {
            return block;
        }
        return block.withHandler(handler);
    }
}
