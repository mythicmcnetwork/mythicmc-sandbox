package com.mythicmc.sandboxmc.build.tools.impl.shape.helix.work;

import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Vec;

/** A helix rising {@code height} blocks from {@code base} along {@code axis}, climbing {@code stretch} blocks per full turn. */
public record HelixGenSettings(
        BlockVec base,
        int radius,
        int stretch,
        int height,
        int thickness,
        Vec axis,
        CreativePattern pattern,
        MaskLookup mask
) {
    public double reach() {
        return reach(thickness);
    }

    public BoundingBox computeBoundingBox() {
        return boundingBox(base, radius, height, thickness, axis);
    }

    /** How far from the strand's centre line a block may sit and still fill. A 1-thick strand uses half a block's diagonal so it never breaks. */
    public static double reach(int thickness) {
        return (thickness - 1) / 2.0 + Math.sqrt(3) / 2;
    }

    /** Unit axis, falling back to straight up. */
    public static Vec unitAxis(Vec axis) {
        return axis.lengthSquared() < 1.0e-6 ? new Vec(0, 1, 0) : axis.normalize();
    }

    /**
     * The blocks whose centres can lie inside the helix's cylinder: its axis runs from -0.5 to height - 0.5
     * along {@code axis}, and a disc of radius r tilted to that axis reaches r * sqrt(1 - a_i^2) along world axis i.
     */
    public static BoundingBox boundingBox(BlockVec base, int radius, int height, int thickness, Vec axis) {
        Vec a = unitAxis(axis);
        Vec from = a.mul(-0.5);
        Vec to = a.mul(height - 0.5);
        double outer = radius + reach(thickness);
        int loX = (int) Math.ceil(Math.min(from.x(), to.x()) - outer * spread(a.x()));
        int loY = (int) Math.ceil(Math.min(from.y(), to.y()) - outer * spread(a.y()));
        int loZ = (int) Math.ceil(Math.min(from.z(), to.z()) - outer * spread(a.z()));
        int hiX = (int) Math.floor(Math.max(from.x(), to.x()) + outer * spread(a.x()));
        int hiY = (int) Math.floor(Math.max(from.y(), to.y()) + outer * spread(a.y()));
        int hiZ = (int) Math.floor(Math.max(from.z(), to.z()) + outer * spread(a.z()));
        return new BoundingBox(hiX - loX + 1, hiY - loY + 1, hiZ - loZ + 1, base.add(loX, loY, loZ));
    }

    private static double spread(double axisComponent) {
        return Math.sqrt(Math.max(0, 1 - axisComponent * axisComponent));
    }
}
