package com.mythicmc.sandboxmc.build.support;

import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import net.minestom.server.coordinate.Point;

public final class PointFmt {
    private PointFmt() {
    }

    public static String fmtVec(Point point) {
        return "(" + NumberFmt.TWO_DECIMAL.format(point.x()) + ", "
                + NumberFmt.TWO_DECIMAL.format(point.y()) + ", "
                + NumberFmt.TWO_DECIMAL.format(point.z()) + ")";
    }

    public static String fmt10k(Point point) {
        return NumberFmt.NO_DECIMAL.format(point.x()) + ", "
                + NumberFmt.NO_DECIMAL.format(point.y()) + ", "
                + NumberFmt.NO_DECIMAL.format(point.z());
    }
}
