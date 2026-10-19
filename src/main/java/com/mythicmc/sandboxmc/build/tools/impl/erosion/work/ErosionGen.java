package com.mythicmc.sandboxmc.build.tools.impl.erosion.work;

import com.mythicmc.sandboxmc.build.support.BoundingBoxUtils;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.tools.impl.erosion.params.ErosionParams;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.BlockVec;

public record ErosionGen(
        BlockVec center,
        MaskLookup mask,
        int radius,
        boolean sphere,
        ErosionParams params
) {
    public static final int DEFAULT_RADIUS = 5;
    public static final int MAX_RADIUS = 21;

    public BoundingBox boundingBox() {
        return BoundingBoxUtils.aroundCenterOdd(center, radius);
    }

    public double radiusSquared() {
        return radius * radius;
    }
}
