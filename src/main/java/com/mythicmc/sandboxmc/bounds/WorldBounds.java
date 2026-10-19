package com.mythicmc.sandboxmc.bounds;

import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;

/**
 * An immutable axis-aligned box of where things are allowed in a world, enforced by {@link WorldBoundsService}; one per sandbox. Pure maths, no world state.
 */
public record WorldBounds(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {

    /**
     * A square column: {@code minXZ..maxXZ} on X and Z, {@code floorY..ceilingY} vertically (a sandbox plot).
     */
    public static WorldBounds box(double minXZ, double maxXZ, double floorY, double ceilingY) {
        return new WorldBounds(minXZ, floorY, minXZ, maxXZ, ceilingY, maxXZ);
    }

    public boolean contains(double x, double y, double z) {
        return x >= minX && x <= maxX
                && y >= minY && y <= maxY
                && z >= minZ && z <= maxZ;
    }

    public boolean contains(Point point) {
        return contains(point.x(), point.y(), point.z());
    }

    /**
     * Whether a whole block cell is inside. On X/Z {@code maxXZ} is the world-border plane, so the cell is inside only when {@code x < maxXZ}; Y bounds are inclusive block levels. Block writes must use this; {@link #contains} is for continuous positions.
     */
    public boolean containsBlock(int x, int y, int z) {
        return x >= minX && x < maxX
                && z >= minZ && z < maxZ
                && y >= minY && y <= maxY;
    }

    public Pos clamp(Pos pos) {
        return new Pos(
                clamp(pos.x(), minX, maxX),
                clamp(pos.y(), minY, maxY),
                clamp(pos.z(), minZ, maxZ),
                pos.yaw(), pos.pitch());
    }

    private static double clamp(double value, double lo, double hi) {
        return Math.max(lo, Math.min(hi, value));
    }
}
