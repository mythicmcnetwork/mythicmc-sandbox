package com.mythicmc.sandboxmc.build.blocks.handlers;

import com.mythicmc.sandboxmc.build.blocks.properties.IntProp;
import net.minestom.server.instance.block.Block;

import java.util.Arrays;
import java.util.List;

public class CauldronBlock {
    public static final List<Block> BLOCKS = Arrays.asList(
            Block.CAULDRON,
            Block.WATER_CAULDRON,
            Block.LAVA_CAULDRON,
            Block.POWDER_SNOW_CAULDRON
    );


    public static final IntProp LEVEL = new IntProp("level", 1, 4);
}
