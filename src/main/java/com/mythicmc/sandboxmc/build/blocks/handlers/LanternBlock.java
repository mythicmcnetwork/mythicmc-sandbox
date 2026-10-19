package com.mythicmc.sandboxmc.build.blocks.handlers;

import java.util.HashSet;
import java.util.List;
import com.mythicmc.sandboxmc.build.blocks.properties.BooleanProp;
import net.minestom.server.instance.block.Block;

import java.util.Set;

public class LanternBlock {
    public static final BooleanProp HANGING = new BooleanProp("hanging");
    public static final BooleanProp WATERLOGGED = WaterBlock.WATERLOGGED;

    public static final Set<Block> BLOCKS = new HashSet<>(List.of(Block.LANTERN, Block.SOUL_LANTERN));
}
