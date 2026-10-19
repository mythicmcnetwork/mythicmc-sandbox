package com.mythicmc.sandboxmc.build.tools.snipe.shape;

import com.mythicmc.sandboxmc.core.gui.listing.cycle.CycleLabelable;
import com.mythicmc.sandboxmc.build.tools.snipe.quick.CubeDisplay;
import com.mythicmc.sandboxmc.build.tools.snipe.quick.NoDisplay;
import com.mythicmc.sandboxmc.build.tools.snipe.quick.QuickDisplay;
import com.mythicmc.sandboxmc.build.tools.snipe.quick.SphereDisplay;
import com.mythicmc.sandboxmc.build.support.WordUtilsK;
import com.mythicmc.sandboxmc.build.support.EnumQuery;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;

import java.util.Arrays;
import java.util.List;

public enum SnipeShape implements CycleLabelable {
    NONE("none"),
    CUBE("cube"),
    SPHERE("sphere"),
    ;

    private final String dbKey;
    private final String name;

    SnipeShape(String dbKey) {
        this.dbKey = dbKey;
        this.name = WordUtilsK.enumName(this);
    }

    public String getDbKey() {
        return dbKey;
    }

    @Override
    public String label() {
        return name;
    }

    public QuickDisplay createQuickDisplay(Instance instance, Player owner) {
        return switch (this) {
            case NONE -> new NoDisplay();
            case CUBE -> new CubeDisplay(instance, owner);
            case SPHERE -> new SphereDisplay(instance, owner);
        };
    }

    public static final EnumQuery<String, SnipeShape> BY_DB_KEY = new EnumQuery<>(values(), t -> t.dbKey);
    public static final List<SnipeShape> LIST_WITHOUT_NONE = Arrays.stream(values()).filter(v -> v != NONE).toList();
}
