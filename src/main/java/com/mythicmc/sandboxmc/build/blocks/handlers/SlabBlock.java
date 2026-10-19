package com.mythicmc.sandboxmc.build.blocks.handlers;

import com.mythicmc.sandboxmc.build.blocks.properties.BooleanProp;
import com.mythicmc.sandboxmc.build.blocks.properties.EnumProp;
import com.mythicmc.sandboxmc.build.blocks.properties.enums.SlabType;

public class SlabBlock {
    public static final EnumProp<SlabType> TYPE = new EnumProp<>("type", SlabType.class);
    public static final BooleanProp WATERLOGGED = WaterBlock.WATERLOGGED;
}
