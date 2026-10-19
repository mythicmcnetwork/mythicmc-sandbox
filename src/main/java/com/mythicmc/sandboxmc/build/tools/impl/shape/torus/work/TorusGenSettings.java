package com.mythicmc.sandboxmc.build.tools.impl.shape.torus.work;

import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.BlockVec;

public record TorusGenSettings(
        BlockVec center,
        int radius,
        int tube,
        CreativePattern pattern,
        boolean hollow,
        MaskLookup mask
) {
    public BoundingBox computeBoundingBox() {
        int spanXZ = (radius + tube) * 2 + 1;
        int spanY = tube * 2 + 1;
        return new BoundingBox(spanXZ, spanY, spanXZ, center.sub(radius + tube, tube, radius + tube));
    }
}
