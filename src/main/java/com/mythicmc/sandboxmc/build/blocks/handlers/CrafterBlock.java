package com.mythicmc.sandboxmc.build.blocks.handlers;

import com.mythicmc.sandboxmc.build.blocks.properties.EnumProp;
import com.mythicmc.sandboxmc.build.blocks.properties.enums.FrontAndTop;

public class CrafterBlock {
    public static final EnumProp<FrontAndTop> ORIENTATION = new EnumProp<>("orientation", FrontAndTop.class);
}
