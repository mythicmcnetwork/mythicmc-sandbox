package com.mythicmc.sandboxmc.build.support;

import com.mythicmc.sandboxmc.build.support.physics.BoundingBoxFace;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;


public final class BoundingBoxUtils {
    private BoundingBoxUtils() {
    }

    public static BoundingBox fromBlock(Point blockPos) {
        return new BoundingBox(1, 1, 1, blockPos.asBlockVec());
    }

    public static Vec dimensions(BoundingBox bb) {
        return new Vec(bb.width(), bb.height(), bb.depth());
    }

    public static BoundingBox aroundCenterOdd(Point center, int radius) {
        Point centerOfCenter = center.add(0.5, 0.5, 0.5);
        Point start = centerOfCenter.sub(radius + 0.5);
        Point end = centerOfCenter.add(radius + 0.5);
        return BoundingBox.fromPoints(start, end);
    }

    public static BoundingBox fromPoints(Point a, Point b) {
        Vec aVec = a.asVec();
        Vec min = aVec.min(b);
        Vec max = aVec.max(b);
        Vec dimensions = max.sub(min);
        return new BoundingBox(dimensions.x(), dimensions.y(), dimensions.z(), min);
    }

    public static int blocksVolume(BlockVec dimensions) {
        return dimensions.blockX() * dimensions.blockY() * dimensions.blockZ();
    }

    public static double blocksVolume(BoundingBox bb) {
        return bb.width() * bb.height() * bb.depth();
    }

    public static long volumeRounded(BoundingBox bb) {
        return Math.round(blocksVolume(bb));
    }

    public static Vec getCenter(BoundingBox bb) {
        Point start = bb.relativeStart();
        Point end = bb.relativeEnd();

        return new Vec(
                (end.x() + start.x()) / 2,
                (end.y() + start.y()) / 2,
                (end.z() + start.z()) / 2
        );
    }

    public static double dimension(BoundingBox bb, Axis axis) {
        return switch (axis) {
            case X -> bb.width();
            case Y -> bb.height();
            case Z -> bb.depth();
        };
    }

    /**
     * Face of {@code bb} pointing along {@code normal}, flattened onto that face's plane. Only the axis and
     * sign of the normal matter.
     */
    public static BoundingBoxFace computeFaceFromNormal(BoundingBox bb, Vec normal) {
        Axis normalAxis = Axis.byVec(normal);
        boolean towardsMax = normalAxis.get(normal) > 0;

        Vec min = new Vec(bb.minX(), bb.minY(), bb.minZ());
        Vec max = new Vec(bb.maxX(), bb.maxY(), bb.maxZ());

        double plane = towardsMax ? normalAxis.get(max) : normalAxis.get(min);
        return new BoundingBoxFace(withAxis(min, normalAxis, plane), withAxis(max, normalAxis, plane));
    }

    private static Vec withAxis(Vec vec, Axis axis, double value) {
        return switch (axis) {
            case X -> vec.withX(value);
            case Y -> vec.withY(value);
            case Z -> vec.withZ(value);
        };
    }

    public static String fmtDimensions(BoundingBox bb) {
        return (int) bb.width() + "x" + (int) bb.height() + "x" + (int) bb.depth();
    }

    public static String fmtDimensions(Vec dimensions) {
        return (int) dimensions.x() + "x" + (int) dimensions.y() + "x" + (int) dimensions.z();
    }
}
