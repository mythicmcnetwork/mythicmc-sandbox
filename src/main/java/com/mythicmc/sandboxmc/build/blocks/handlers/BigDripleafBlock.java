package com.mythicmc.sandboxmc.build.blocks.handlers;

import com.mythicmc.sandboxmc.build.blocks.properties.BooleanProp;
import com.mythicmc.sandboxmc.build.blocks.properties.EnumProp;
import com.mythicmc.sandboxmc.build.blocks.properties.enums.BigDripleafTilt;

public class BigDripleafBlock extends FacingXZBlock {
    public static final EnumProp<BigDripleafTilt> TILT = new EnumProp<>("tilt", BigDripleafTilt.class);
    public static final BooleanProp WATERLOGGED = WaterBlock.WATERLOGGED;
}
