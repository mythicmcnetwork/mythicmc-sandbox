package com.mythicmc.sandboxmc.build.support;

import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;

public enum Axis {
    X,
    Y,
    Z;

    public double get(Point point) {
        return switch (this) {
            case X -> point.x();
            case Y -> point.y();
            case Z -> point.z();
        };
    }

    public static Axis byVec(Vec vec) {
        double ax = Math.abs(vec.x());
        double ay = Math.abs(vec.y());
        double az = Math.abs(vec.z());
        if (ax >= ay && ax >= az) return X;
        if (ay >= ax && ay >= az) return Y;
        return Z;
    }
}
