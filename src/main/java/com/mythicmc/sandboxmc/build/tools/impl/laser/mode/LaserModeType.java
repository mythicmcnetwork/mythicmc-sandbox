package com.mythicmc.sandboxmc.build.tools.impl.laser.mode;

import com.mythicmc.sandboxmc.core.gui.listing.cycle.CycleLabelable;
import com.mythicmc.sandboxmc.build.tools.impl.laser.mode.impl.CircleLaserMode;
import com.mythicmc.sandboxmc.build.tools.impl.laser.mode.impl.CubeLaserMode;
import com.mythicmc.sandboxmc.build.tools.impl.laser.mode.impl.SphereLaserMode;
import com.mythicmc.sandboxmc.build.tools.impl.laser.mode.impl.SquareLaserMode;
import com.mythicmc.sandboxmc.build.support.EnumQuery;
import com.mythicmc.sandboxmc.text.Strings;

public enum LaserModeType implements CycleLabelable {
    CUBE("cube", Strings.text("build.tools.impl.laser.mode.laser-mode-type.cube"), true),
    SPHERE("sphere", Strings.text("build.tools.impl.laser.mode.laser-mode-type.sphere"), true),

    SQUARE("square", Strings.text("build.tools.impl.laser.mode.laser-mode-type.square"), false),
    CIRCLE("circle", Strings.text("build.tools.impl.laser.mode.laser-mode-type.circle"), false),
    ;

    private final String dbKey;
    private final String label;
    private final boolean threeDimensions;

    LaserModeType(String dbKey, String label, boolean threeDimensions) {
        this.dbKey = dbKey;
        this.label = label;
        this.threeDimensions = threeDimensions;
    }

    public String getDbKey() {
        return dbKey;
    }

    @Override
    public String label() {
        return label;
    }

    public boolean is3d() {
        return threeDimensions;
    }

    public LaserMode create() {
        return switch (this) {
            case CUBE -> new CubeLaserMode();
            case SPHERE -> new SphereLaserMode();
            case SQUARE -> new SquareLaserMode();
            case CIRCLE -> new CircleLaserMode();
        };
    }

    public static final EnumQuery<String, LaserModeType> BY_DB_KEY = new EnumQuery<>(LaserModeType.values(), l -> l.dbKey);
}
