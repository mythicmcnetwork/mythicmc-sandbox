package com.mythicmc.sandboxmc.build.tools.impl.shape.walls.work;

import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import net.minestom.server.collision.BoundingBox;

public record WallsGenSettings(
        BoundingBox boundingBox,
        CreativePattern pattern,
        MaskLookup mask,
        boolean floor,
        boolean roof
) {
    public static final int MAX_SIZE = 160;
}
