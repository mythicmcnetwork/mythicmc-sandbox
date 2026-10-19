package com.mythicmc.sandboxmc.build.tools.impl.blend.work;

import com.mythicmc.sandboxmc.build.support.BoundingBoxUtils;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.tools.impl.blend.BlendSampling;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.BlockVec;

public record BlendGen(
        BlockVec center,
        MaskLookup mask,
        int radius,
        BlendSampling sampling,
        boolean sphere,
        boolean doNotSampleAir,
        boolean doNotSampleLiquid,
        boolean doNotChangeOnTies
) {
    public BoundingBox boundingBox() {
        return BoundingBoxUtils.aroundCenterOdd(center, radius);
    }

    public int radiusSquared() {
        return radius * radius;
    }
}
