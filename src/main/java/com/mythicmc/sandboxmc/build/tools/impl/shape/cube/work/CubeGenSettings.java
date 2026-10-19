package com.mythicmc.sandboxmc.build.tools.impl.shape.cube.work;

import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import net.minestom.server.collision.BoundingBox;

public record CubeGenSettings(
        BoundingBox boundingBox,
        CreativePattern pattern,
        MaskLookup mask,
        boolean hollow
) {
    public static final int MAX_SIZE = 160;

    public boolean isCube() {
        double width = boundingBox.width();
        double height = boundingBox.height();
        double depth = boundingBox.depth();
        return width == height && height == depth;
    }
}
