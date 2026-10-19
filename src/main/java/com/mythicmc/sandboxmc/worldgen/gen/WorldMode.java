package com.mythicmc.sandboxmc.worldgen.gen;

public enum WorldMode {

    LAND, FLAT, SKY, VOID;

    public boolean isEmpty() {
        return this == SKY || this == VOID;
    }

    public static WorldMode byName(String name) {
        if (name == null) {
            return LAND;
        }
        for (WorldMode mode : values()) {
            if (mode.name().equalsIgnoreCase(name)) {
                return mode;
            }
        }
        return LAND;
    }
}
