package com.mythicmc.sandboxmc.build.blocks.handlers;

import com.mythicmc.sandboxmc.build.blocks.properties.BlockProp;
import com.mythicmc.sandboxmc.build.blocks.properties.BooleanProp;
import com.mythicmc.sandboxmc.build.blocks.properties.EnumProp;
import com.mythicmc.sandboxmc.build.blocks.properties.enums.FacingXZ;


public class DoorBlock {
    public static final EnumProp<FacingXZ> FACING = BlockProp.FACING_XZ;
    public static final EnumProp<Half> HALF = new EnumProp<>("half", Half.class);
    public static final BooleanProp OPEN = new BooleanProp("open");
    public static final BooleanProp POWERED = new BooleanProp("powered");


    public enum Half {
        LOWER,
        UPPER,
        ;

        public Half opposite() {
            return this == LOWER ? UPPER : LOWER;
        }
    }

    public enum Hinge {
        LEFT,
        RIGHT,
        ;

        public Hinge opposite() {
            return this == LEFT ? RIGHT : LEFT;
        }
    }
}
