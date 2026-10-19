package com.mythicmc.sandboxmc.build.patterns;

import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import org.jetbrains.annotations.Nullable;

public record PatternContext(@Nullable Point min, @Nullable Point max) {
    public static final PatternContext NONE = new PatternContext(null, null);

    /** Inclusive block corners. */
    public static PatternContext of(@Nullable BoundingBox box) {
        if (box == null) {
            return NONE;
        }
        Vec start = box.relativeStart();
        Point end = start.add(
                Math.max(0, box.width() - 1),
                Math.max(0, box.height() - 1),
                Math.max(0, box.depth() - 1));
        return new PatternContext(start, end);
    }

    public boolean hasRegion() {
        return min != null && max != null;
    }
}
