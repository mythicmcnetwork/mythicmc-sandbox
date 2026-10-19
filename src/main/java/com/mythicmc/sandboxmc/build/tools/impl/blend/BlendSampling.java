package com.mythicmc.sandboxmc.build.tools.impl.blend;

import com.mythicmc.sandboxmc.core.gui.listing.cycle.CycleLabelable;
import com.mythicmc.sandboxmc.build.support.WordUtilsK;
import com.mythicmc.sandboxmc.build.support.CardinalDirection;
import com.mythicmc.sandboxmc.build.support.EnumQuery;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.coordinate.Vec;

import java.util.Arrays;

public enum BlendSampling implements CycleLabelable {
    CARDINAL("cardinal"),
    CUBE("cube"),
    DOUBLE("double"),
    ;

    private final String dbKey;
    private final Vec[] offsets;
    private final String name;

    BlendSampling(String dbKey) {
        this.dbKey = dbKey;
        this.offsets = switch (this) {
            case CARDINAL -> Arrays.stream(CardinalDirection.values())
                    .map(CardinalDirection::vec)
                    .toArray(Vec[]::new);
            case CUBE -> rangeToOffsets(new int[] {-1, 0, 1});
            case DOUBLE -> rangeToOffsets(new int[] { -2, -1, 0, 1, 2 });
        };
        this.name = WordUtilsK.enumName(this);
    }

    public String getDbKey() {
        return dbKey;
    }

    public Vec[] getOffsets() {
        return offsets;
    }

    @Override
    public String label() {
        return name;
    }

    @Override
    public String subLabel() {
        return switch (this) {
            case CARDINAL -> Strings.text("build.tools.impl.blend.blend-sampling.cardinal.sub-label");
            case CUBE -> Strings.text("build.tools.impl.blend.blend-sampling.cube.sub-label");
            case DOUBLE -> Strings.text("build.tools.impl.blend.blend-sampling.double.sub-label");
        };
    }

    private static Vec[] rangeToOffsets(int[] range) {
        int volume = range.length * range.length * range.length;
        Vec[] offsets = new Vec[volume];
        int i = 0;
        for (int x : range) {
            for (int y : range) {
                for (int z : range) {
                    offsets[i] = new Vec(x, y, z);
                    ++i;
                }
            }
        }
        return offsets;
    }

    public static final EnumQuery<String, BlendSampling> BY_DB_KEY = new EnumQuery<>(values(), s -> s.dbKey);
}
