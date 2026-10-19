package com.mythicmc.sandboxmc.block;

import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockManager;
import org.everbuild.blocksandstuff.blocks.behavior.WoodenTrapDoorOpenRule;

import java.util.List;

/** Makes copper trapdoors open on click: the library only gives wooden trapdoors a handler. */
public final class CopperTrapdoorOpen {

    private static final List<Block> TRAPDOORS = List.of(
            Block.COPPER_TRAPDOOR,
            Block.EXPOSED_COPPER_TRAPDOOR,
            Block.WEATHERED_COPPER_TRAPDOOR,
            Block.OXIDIZED_COPPER_TRAPDOOR,
            Block.WAXED_COPPER_TRAPDOOR,
            Block.WAXED_EXPOSED_COPPER_TRAPDOOR,
            Block.WAXED_WEATHERED_COPPER_TRAPDOOR,
            Block.WAXED_OXIDIZED_COPPER_TRAPDOOR);

    private CopperTrapdoorOpen() {
    }

    public static void register() {
        BlockManager blocks = MinecraftServer.getBlockManager();
        for (Block trapdoor : TRAPDOORS) {
            blocks.registerHandler(trapdoor.name(), () -> new WoodenTrapDoorOpenRule(trapdoor));
        }
    }
}
