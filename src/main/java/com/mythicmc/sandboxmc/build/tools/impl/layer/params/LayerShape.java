package com.mythicmc.sandboxmc.build.tools.impl.layer.params;

import com.mythicmc.sandboxmc.core.gui.listing.cycle.CycleLabelable;
import com.mythicmc.sandboxmc.build.support.WordUtilsK;
import com.mythicmc.sandboxmc.build.support.EnumQuery;

public enum LayerShape implements CycleLabelable {
    SQUARE("square"),
    CIRCLE("circle"),
    ;

    private final String dbKey;
    private final String label;

    LayerShape(String dbKey) {
        this.dbKey = dbKey;
        this.label = WordUtilsK.enumName(this);
    }

    public String getDbKey() {
        return dbKey;
    }

    @Override
    public String label() {
        return label;
    }

    public static final EnumQuery<String, LayerShape> BY_DB_KEY = new EnumQuery<>(values(), l -> l.dbKey);
}
