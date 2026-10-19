package com.mythicmc.sandboxmc.build.tools.impl.laser.work;

import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.tools.impl.laser.mode.LaserModeType;
import net.minestom.server.coordinate.Vec;

public record LaserGenSettings(
        CreativePattern pattern,
        MaskLookup mask,
        Vec eyePos,
        Vec end,
        LaserModeType mode,
        int radius,
        double offset,
        boolean ignoreBlocks
) {
    public static final int DEFAULT_RADIUS = 1;
    public static final int MAX_RADIUS = 7;

    public static final int DEFAULT_OFFSET = 2;
    public static final int MAX_OFFSET = 9;
}
