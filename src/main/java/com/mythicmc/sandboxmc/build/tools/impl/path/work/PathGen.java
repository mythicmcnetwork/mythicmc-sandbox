package com.mythicmc.sandboxmc.build.tools.impl.path.work;

import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;

import java.util.List;

// Path geometry: a polyline through the picked block centres, widened sideways and optionally extruded up.
// Width is horizontal, never a 3D radius (a round tube made a flat 3-wide path 3 blocks tall): the
// cross-section is a slab `width` across, one block thick, plus `height` extra layers.
public record PathGen(
        List<Point> points,
        MaskLookup mask,
        CreativePattern pattern,
        int width,
        int height
) {
    // The cap bounds the tool item data and the preview entity count.
    public static final int MAX_POINTS = 100;

    public int segmentCount() {
        return Math.max(0, points.size() - 1);
    }

    public double radius() {
        return width / 2.0;
    }

    // Block centres, so an odd width lands symmetrically on the clicked blocks instead of half a block off.
    private static Vec center(Point blockPos) {
        return new Vec(blockPos.blockX() + 0.5, blockPos.blockY() + 0.5, blockPos.blockZ() + 0.5);
    }

    public double totalLength() {
        return totalLength(points);
    }

    public static double totalLength(List<Point> points) {
        double length = 0;
        for (int i = 0; i + 1 < points.size(); ++i) {
            length += points.get(i).distance(points.get(i + 1));
        }
        return length;
    }

    public BoundingBox segmentBox(int segment) {
        return box(points.get(segment), points.get(segment + 1), width, height);
    }

    public BoundingBox computeBoundingBox() {
        if (points.isEmpty()) {
            return new BoundingBox(1, 1, 1, Vec.ZERO);
        }

        Point first = points.getFirst();
        int minX = first.blockX(), minY = first.blockY(), minZ = first.blockZ();
        int maxX = minX, maxY = minY, maxZ = minZ;

        for (Point point : points) {
            minX = Math.min(minX, point.blockX());
            minY = Math.min(minY, point.blockY());
            minZ = Math.min(minZ, point.blockZ());
            maxX = Math.max(maxX, point.blockX());
            maxY = Math.max(maxY, point.blockY());
            maxZ = Math.max(maxZ, point.blockZ());
        }

        int sidePad = (int) Math.ceil(width / 2.0);
        return new BoundingBox(
                (maxX + sidePad) - (minX - sidePad) + 1,
                (maxY + height) - minY + 1,
                (maxZ + sidePad) - (minZ - sidePad) + 1,
                new Vec(minX - sidePad, minY, minZ - sidePad)
        );
    }

    private static BoundingBox box(Point a, Point b, int width, int height) {
        int sidePad = (int) Math.ceil(width / 2.0);

        int minX = Math.min(a.blockX(), b.blockX()) - sidePad;
        int minZ = Math.min(a.blockZ(), b.blockZ()) - sidePad;
        int minY = Math.min(a.blockY(), b.blockY());

        int maxX = Math.max(a.blockX(), b.blockX()) + sidePad;
        int maxZ = Math.max(a.blockZ(), b.blockZ()) + sidePad;
        int maxY = Math.max(a.blockY(), b.blockY()) + height;

        return new BoundingBox(
                maxX - minX + 1,
                maxY - minY + 1,
                maxZ - minZ + 1,
                new Vec(minX, minY, minZ)
        );
    }

    public boolean contains(Point blockPos) {
        for (int i = 0; i < segmentCount(); ++i) {
            if (containsInSegment(i, blockPos)) {
                return true;
            }
        }
        return false;
    }

    public boolean containsInSegment(int segment, Point blockPos) {
        Vec center = center(blockPos);
        Vec start = center(points.get(segment));
        Vec end = center(points.get(segment + 1));

        double spanX = end.x() - start.x();
        double spanZ = end.z() - start.z();
        double horizontalLengthSq = spanX * spanX + spanZ * spanZ;

        if (horizontalLengthSq < Vec.EPSILON) {
            double dx = center.x() - start.x();
            double dz = center.z() - start.z();
            if (Math.sqrt(dx * dx + dz * dz) > radius()) {
                return false;
            }
            double minY = Math.min(start.y(), end.y());
            double maxY = Math.max(start.y(), end.y());
            return center.y() >= minY - 0.5 && center.y() <= maxY + 0.5 + height;
        }

        // Project horizontally so a sloped path keeps a constant ground width and block height never matters.
        double t = Math.clamp(
                ((center.x() - start.x()) * spanX + (center.z() - start.z()) * spanZ) / horizontalLengthSq,
                0.0, 1.0);

        double closestX = start.x() + spanX * t;
        double closestZ = start.z() + spanZ * t;
        double dx = center.x() - closestX;
        double dz = center.z() - closestZ;
        if (Math.sqrt(dx * dx + dz * dz) > radius()) {
            return false;
        }

        double closestY = start.y() + (end.y() - start.y()) * t;
        double above = center.y() - closestY;
        return above >= -0.5 && above <= 0.5 + height;
    }
}
