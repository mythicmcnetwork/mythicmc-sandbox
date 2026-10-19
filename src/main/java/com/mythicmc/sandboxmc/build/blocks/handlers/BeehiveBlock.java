package com.mythicmc.sandboxmc.build.blocks.handlers;

import java.util.HashSet;
import java.util.List;
import com.mythicmc.sandboxmc.build.blocks.properties.IntProp;
import net.minestom.server.instance.block.Block;

import java.util.Set;

public class BeehiveBlock extends FacingXZBlock {
    public static final IntProp HONEY_LEVEL = new IntProp("honey_level", 6);

    public static final Set<Block> BLOCKS = new HashSet<>(List.of(Block.BEE_NEST, Block.BEEHIVE));
}
