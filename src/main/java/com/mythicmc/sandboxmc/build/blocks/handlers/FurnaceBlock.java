package com.mythicmc.sandboxmc.build.blocks.handlers;

import java.util.HashSet;
import java.util.List;
import com.mythicmc.sandboxmc.build.blocks.properties.BooleanProp;
import net.minestom.server.instance.block.Block;

import java.util.Set;

public class FurnaceBlock {

    public static final Set<Block> BLOCKS = new HashSet<>(List.of(
            Block.FURNACE,
            Block.BLAST_FURNACE,
            Block.SMOKER
    ));

    public static final BooleanProp LIT = new BooleanProp("lit");
}
