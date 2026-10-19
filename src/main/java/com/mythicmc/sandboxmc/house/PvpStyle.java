package com.mythicmc.sandboxmc.house;

import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

/** Only the stored choice and its menu presentation; the combat mechanics live in PvpService. */
public enum PvpStyle {

    MODERN("modern", Strings.text("house.pvp-style.modern.label"), Material.NETHERITE_SWORD, "#54b4f0",
            Strings.text("house.pvp-style.modern.description")),

    LEGACY("legacy", Strings.text("house.pvp-style.legacy.label"), Material.WOODEN_SWORD, "#F5A05C",
            Strings.text("house.pvp-style.legacy.description"));

    private final String id;
    private final String label;
    private final Material icon;
    private final String color;
    private final String description;

    PvpStyle(String id, String label, Material icon, String color, String description) {
        this.id = id;
        this.label = label;
        this.icon = icon;
        this.color = color;
        this.description = description;
    }

    public String id() {
        return id;
    }

    public String label() {
        return label;
    }

    public Material icon() {
        return icon;
    }

    public String color() {
        return color;
    }

    public String description() {
        return description;
    }

    public PvpStyle next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public static PvpStyle fromId(String id) {
        for (PvpStyle style : values()) {
            if (style.id.equals(id)) {
                return style;
            }
        }
        return null;
    }
}
