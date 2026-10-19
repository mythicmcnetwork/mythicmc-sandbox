package com.mythicmc.sandboxmc.build.blocks.handlers.signs;

import com.mythicmc.sandboxmc.build.blocks.handlers.WaterBlock;
import com.mythicmc.sandboxmc.build.blocks.properties.BooleanProp;
import com.mythicmc.sandboxmc.build.blocks.properties.IntProp;

public class CeilingHangingSignBlock {
    public static final BooleanProp ATTACHED = new BooleanProp("attached");
    public static final IntProp ROTATION = new IntProp("rotation", 16);
    public static final BooleanProp WATERLOGGED = WaterBlock.WATERLOGGED;
}
