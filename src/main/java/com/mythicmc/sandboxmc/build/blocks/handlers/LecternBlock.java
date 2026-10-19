package com.mythicmc.sandboxmc.build.blocks.handlers;

import com.mythicmc.sandboxmc.build.blocks.properties.BooleanProp;
import com.mythicmc.sandboxmc.build.blocks.properties.EnumProp;
import com.mythicmc.sandboxmc.build.blocks.properties.enums.FacingXZ;

public class LecternBlock {
    public static final EnumProp<FacingXZ> FACING = FacingXZBlock.FACING_XZ;
    public static final BooleanProp HAS_BOOK = new BooleanProp("has_book");
    public static final BooleanProp POWERED = new BooleanProp("powered");
}
