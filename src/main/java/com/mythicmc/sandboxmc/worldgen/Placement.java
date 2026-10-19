package com.mythicmc.sandboxmc.worldgen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Embedded defaults shipped inside the .sdec; keep every field a plain mutable value that Gson round-trips with no
 * adapter.
 */
public final class Placement {

    public enum Vertical { SURFACE, UNDERGROUND, FLOATING, OCEAN_FLOOR }

    /**
     * The linchpin of reseed: the same decoration lands on different terrain every seed, so without conform a build
     * clips a hillside.
     */
    public enum Conform { NONE, SNAP, FOUNDATION, CARVE }

    /** Biome id to weight; empty means any biome. */
    public Map<String, Integer> biomeAffinity = new LinkedHashMap<>();

    public double chance = 1.0;

    public int count = 1;

    public int spacing = 0;

    public Vertical vertical = Vertical.SURFACE;

    public Conform conform = Conform.SNAP;

    /** Valid ground block ids (namespaced, state-insensitive). Empty = any. */
    public List<String> placeOn = new ArrayList<>();

    /** Allowed rotations in degrees: any of 0/90/180/270. Empty is treated as {0}. */
    public List<Integer> rotations = new ArrayList<>();

    public boolean allowMirror = false;
}
