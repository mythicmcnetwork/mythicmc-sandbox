package com.mythicmc.sandboxmc.build.masks;

import com.mythicmc.sandboxmc.build.support.EnumQuery;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.item.Material;

public enum MasksUnion {
    OR("or", Strings.text("build.masks.masks-union.or.name"), NamedTextColor.BLUE, Material.TORCHFLOWER),
    AND("and", Strings.text("build.masks.masks-union.and.name"), TextColor.color(247, 148, 56), Material.TORCHFLOWER_SEEDS);

    private final String dbKey;
    private final String name;
    private final TextColor color;
    private final Material icon;

    MasksUnion(String dbKey, String name, TextColor color, Material icon) {
        this.dbKey = dbKey;
        this.name = name;
        this.color = color;
        this.icon = icon;
    }

    public String getDbKey() {
        return dbKey;
    }

    public String getName() {
        return name;
    }

    public String getNameMM() {
        return "<" + color.asHexString() + ">" + name;
    }

    public Material getIcon() {
        return icon;
    }

    public MasksUnion toggle() {
        return this == OR ? AND : OR;
    }

    public static final EnumQuery<String, MasksUnion> BY_DB_KEY = new EnumQuery<>(values(), m -> m.dbKey);
}
