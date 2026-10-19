package com.mythicmc.sandboxmc.build.tools.impl.shape.spike.work;

import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Vec;

public record SpikeGenSettings(
        BlockVec center,
        CreativePattern pattern,
        MaskLookup mask,
        double radius,
        double height,
        double chunkiness,
        boolean hollow,
        boolean odd,
        Vec direction
) {
    public static final double DEFAULT_RADIUS = 4;
    public static final double DEFAULT_HEIGHT = 8;
    public static final double DEFAULT_CHUNKINESS = 1;

    public static final double MAX_RADIUS = 80;
    public static final double MAX_HEIGHT = 80;
    public static final double MAX_CHUNKINESS = 8;

    public Vec base() {
        return center.asVec().add(0.5, 0.5, 0.5);
    }

    /** The effective base radius, half a block wider when the shape is on the grid rather than centred. */
    public double effectiveRadius() {
        return radius + (odd ? 0.5 : 1.0);
    }

    /** A block-aligned box that fully contains the cone for any orientation. The work filters inside it. */
    public BoundingBox computeBoundingBox() {
        Vec base = base();
        Vec axis = direction.lengthSquared() < 1e-6 ? new Vec(0, 1, 0) : direction.normalize();
        Vec tip = base.add(axis.mul(height));
        double margin = effectiveRadius() + 1.0;

        int loX = (int) Math.floor(Math.min(base.x(), tip.x()) - margin);
        int loY = (int) Math.floor(Math.min(base.y(), tip.y()) - margin);
        int loZ = (int) Math.floor(Math.min(base.z(), tip.z()) - margin);
        int hiX = (int) Math.ceil(Math.max(base.x(), tip.x()) + margin);
        int hiY = (int) Math.ceil(Math.max(base.y(), tip.y()) + margin);
        int hiZ = (int) Math.ceil(Math.max(base.z(), tip.z()) + margin);

        Vec lo = new Vec(loX, loY, loZ);
        return new BoundingBox(hiX - loX, hiY - loY, hiZ - loZ, lo);
    }
}
