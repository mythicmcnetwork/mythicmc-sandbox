package com.mythicmc.sandboxmc.region;

import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Point;

/**
 * One shaped cuboid of a {@link Region}: whole-block corners, inclusive on every axis; {@link #shape} decides which
 * points inside count. A region is the union of its boxes. A null shape (older save) reads as CUBOID via {@link
 * #effectiveShape()}.
 */
public record RegionBox(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, RegionShape shape) {

    public static RegionBox of(BlockVec a, BlockVec b) {
        return of(a, b, RegionShape.CUBOID);
    }

    public static RegionBox of(BlockVec a, BlockVec b, RegionShape shape) {
        return new RegionBox(
                Math.min(a.blockX(), b.blockX()),
                Math.min(a.blockY(), b.blockY()),
                Math.min(a.blockZ(), b.blockZ()),
                Math.max(a.blockX(), b.blockX()),
                Math.max(a.blockY(), b.blockY()),
                Math.max(a.blockZ(), b.blockZ()),
                shape);
    }

    public RegionShape effectiveShape() {
        return shape == null ? RegionShape.CUBOID : shape;
    }

    public RegionBox withShape(RegionShape newShape) {
        return new RegionBox(minX, minY, minZ, maxX, maxY, maxZ, newShape);
    }

    public boolean contains(Point p) {
        double x = p.x(), y = p.y(), z = p.z();
        // Bounding-box reject first: cheap, and exact for a cuboid.
        if (x < minX || x >= maxX + 1 || y < minY || y >= maxY + 1 || z < minZ || z >= maxZ + 1) {
            return false;
        }
        return switch (effectiveShape()) {
            case CUBOID -> true;
            case SPHERE -> {
                double nx = norm(x, minX, maxX), ny = norm(y, minY, maxY), nz = norm(z, minZ, maxZ);
                yield nx * nx + ny * ny + nz * nz <= 1.0;
            }
            case CYLINDER -> {
                double nx = norm(x, minX, maxX), nz = norm(z, minZ, maxZ);
                yield nx * nx + nz * nz <= 1.0;
            }
        };
    }

    private static double norm(double v, int min, int max) {
        double center = (min + max + 1) / 2.0;
        double radius = (max - min + 1) / 2.0;
        return radius <= 0 ? 0 : (v - center) / radius;
    }

    public long volume() {
        long bbox = (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
        return switch (effectiveShape()) {
            case CUBOID -> bbox;
            case SPHERE -> Math.round(bbox * (Math.PI / 6.0));
            case CYLINDER -> Math.round(bbox * (Math.PI / 4.0));
        };
    }
}
