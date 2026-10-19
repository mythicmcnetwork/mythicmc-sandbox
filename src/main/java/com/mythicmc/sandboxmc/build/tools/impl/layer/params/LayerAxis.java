package com.mythicmc.sandboxmc.build.tools.impl.layer.params;

import com.mythicmc.sandboxmc.core.gui.listing.cycle.CycleLabelable;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cube.menu.CubeDimensionButton;
import com.mythicmc.sandboxmc.build.support.WordUtilsK;
import com.mythicmc.sandboxmc.build.support.Axis;
import com.mythicmc.sandboxmc.build.support.CardinalDirection;
import com.mythicmc.sandboxmc.build.support.EnumQuery;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.network.player.ResolvableProfile;
import org.jetbrains.annotations.Nullable;

public enum LayerAxis implements CycleLabelable {
    AUTO("auto"),
    X("x"),
    Y("y"),
    Z("z"),
    ;

    private final String dbKey;
    private final String label;

    LayerAxis(String dbKey) {
        this.dbKey = dbKey;
        this.label = WordUtilsK.enumName(this);
    }

    public String getDbKey() {
        return dbKey;
    }

    public Axis computeAxis(BuildPlayer player) {
        if (this == AUTO) {
            Vec dir = player.getLookVec();
            return CardinalDirection.closestDir(dir).axis();
        }
        return getAxis();
    }

    @Nullable
    public Axis getAxis() {
        return switch (this) {
            case X -> Axis.X;
            case Y -> Axis.Y;
            case Z -> Axis.Z;
            default -> null;
        };
    }

    public ItemBuilder2 getIcon() {
        if (this == AUTO) {
            return MenuStack.ofHead("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMzZkZTMzMTQzODJiMjEwYjM0ZThjMWI1ZDI1YWU0Yjc1Yjg0OTA0NmU4ZWEwZWYwZTgwMGEzMjhiYWFiNWY3ZSJ9fX0=");
        }
        ResolvableProfile headProfile = CubeDimensionButton.getHead(getAxis());
        return MenuStack.ofHead(headProfile);
    }

    @Override
    public String label() {
        return label;
    }

    @Override
    public @Nullable String subLabel() {
        if (this == AUTO) {
            return Strings.text("build.tools.impl.layer.params.layer-axis.sub-label.auto");
        }
        return null;
    }

    public static final EnumQuery<String, LayerAxis> BY_DB_KEY = new EnumQuery<>(values(), v -> v.dbKey);
}
