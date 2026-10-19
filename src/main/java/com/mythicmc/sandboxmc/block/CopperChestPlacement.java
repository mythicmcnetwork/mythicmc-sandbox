package com.mythicmc.sandboxmc.block;

import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.block.Block;
import org.everbuild.blocksandstuff.blocks.placement.ChestPlacementRule;

import java.util.List;

/** Gives copper chests chest placement (facing, double-chest pairing); the library predates them. */
public final class CopperChestPlacement {

    private static final List<Block> VARIANTS = List.of(
            Block.COPPER_CHEST, Block.EXPOSED_COPPER_CHEST,
            Block.WEATHERED_COPPER_CHEST, Block.OXIDIZED_COPPER_CHEST,
            Block.WAXED_COPPER_CHEST, Block.WAXED_EXPOSED_COPPER_CHEST,
            Block.WAXED_WEATHERED_COPPER_CHEST, Block.WAXED_OXIDIZED_COPPER_CHEST);

    private CopperChestPlacement() {
    }

    public static void register() {
        for (Block block : VARIANTS) {
            MinecraftServer.getBlockManager().registerBlockPlacementRule(new ChestPlacementRule(block));
        }
    }
}
