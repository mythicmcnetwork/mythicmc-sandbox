package com.mythicmc.sandboxmc.build.blocks.handlers;

import com.mythicmc.sandboxmc.build.blocks.properties.EnumProp;
import com.mythicmc.sandboxmc.build.blocks.properties.enums.FacingHopper;

public class HopperBlock {
    public static final EnumProp<FacingHopper> FACING = new EnumProp<>("facing", FacingHopper.class);
}
