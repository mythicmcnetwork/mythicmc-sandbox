package com.mythicmc.sandboxmc.build.blocks.handlers;

import com.mythicmc.sandboxmc.build.blocks.family.BlockFamily;
import com.mythicmc.sandboxmc.build.blocks.properties.BlockProp;
import com.mythicmc.sandboxmc.build.blocks.properties.BooleanProp;
import com.mythicmc.sandboxmc.build.blocks.properties.EnumProp;
import com.mythicmc.sandboxmc.build.blocks.properties.enums.FacingXZ;
import net.minestom.server.instance.block.Block;

import java.util.Set;

public class FenceGateBlock {
    public static final EnumProp<FacingXZ> FACING = BlockProp.FACING_XZ;
    public static final BooleanProp IN_WALL = new BooleanProp("in_wall");
    public static final BooleanProp OPEN = new BooleanProp("open");
    public static final BooleanProp POWERED = new BooleanProp("powered");

    public static final Set<Block> BLOCKS = BlockFamily.getBlocksOfVariant(BlockFamily.Variant.FENCE_GATE);
}
