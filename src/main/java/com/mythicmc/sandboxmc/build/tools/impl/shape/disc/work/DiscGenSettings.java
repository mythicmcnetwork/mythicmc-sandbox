package com.mythicmc.sandboxmc.build.tools.impl.shape.disc.work;

import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.BlockVec;

public record DiscGenSettings(
        BlockVec center,
        int radius,
        CreativePattern pattern,
        boolean hollow,
        MaskLookup mask
) {
    public BoundingBox computeBoundingBox() {
        int side = radius * 2 + 1;
        return new BoundingBox(side, 1, side, center.sub(radius, 0, radius));
    }
}
