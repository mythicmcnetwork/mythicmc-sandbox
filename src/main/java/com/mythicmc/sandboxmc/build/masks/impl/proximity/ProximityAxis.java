package com.mythicmc.sandboxmc.build.masks.impl.proximity;

import com.mythicmc.sandboxmc.core.gui.listing.cycle.CycleLabelable;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.support.Axis;
import com.mythicmc.sandboxmc.build.support.EnumQuery;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cube.menu.CubeDimensionButton;
import com.mythicmc.sandboxmc.text.Strings;
import org.jetbrains.annotations.Nullable;

public enum ProximityAxis implements CycleLabelable {
    ALL("all"),
    AUTO("auto"),
    X("x"),
    Y("y"),
    Z("z");

    private final String dbKey;
    private final String name;

    ProximityAxis(String dbKey) {
        this.dbKey = dbKey;
        this.name = name().charAt(0) + name().substring(1).toLowerCase();
    }

    public String getDbKey() {
        return dbKey;
    }

    @Override
    public String label() {
        return name;
    }

    @Override
    public @Nullable String subLabel() {
        return switch (this) {
            case ALL -> Strings.text("build.masks.impl.proximity.proximity-axis.sub-label.all");
            case AUTO -> Strings.text("build.masks.impl.proximity.proximity-axis.sub-label.auto");
            default -> null;
        };
    }

    public Axis getAxis() {
        return switch (this) {
            case X -> Axis.X;
            case Y -> Axis.Y;
            case Z -> Axis.Z;
            default -> throw new IllegalStateException("No axis for " + this);
        };
    }

    public ItemBuilder2 getIcon() {
        if (this == ALL) {
            return MenuStack.ofHead("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNWRkMjJkYjhjNmUyMzhmYjhjYzA4MTlkMDJhNjU0MDMyOTdkNjNiNjdjNmM3Y2U2YjQzYmM4MjkxODk4MzdmNCJ9fX0=");
        }
        if (this == AUTO) {
            return MenuStack.ofHead("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMzZkZTMzMTQzODJiMjEwYjM0ZThjMWI1ZDI1YWU0Yjc1Yjg0OTA0NmU4ZWEwZWYwZTgwMGEzMjhiYWFiNWY3ZSJ9fX0=");
        }
        return MenuStack.ofHead(CubeDimensionButton.getHead(getAxis()));
    }

    public static final EnumQuery<String, ProximityAxis> BY_DB_KEY = new EnumQuery<>(values(), t -> t.dbKey);
}
