package com.mythicmc.sandboxmc.worldgen.gen;

public enum WorldMode {

    LAND, FLAT, SKY, VOID;

    public static WorldMode byName(String name) {
        return GenContext.enumOr(WorldMode.class, name, LAND);
    }
}
