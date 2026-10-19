package com.mythicmc.sandboxmc.region;

import module java.base;

import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

/** The tabs of the region properties screen; each {@link RegionProperty} sits in exactly one. */
public enum PropertyCategory {
    GENERAL("⚙", "#5EC8D8", Material.COMPASS),
    COMBAT("⚔", "#FF5C5C", Material.IRON_SWORD),
    HEALTH("❤", "#FF7EB6", Material.GOLDEN_APPLE),
    BUILDING("⛏", "#FFB347", Material.DIAMOND_PICKAXE),
    ITEMS("🎒", "#FFE056", Material.CHEST),
    MOVEMENT("🏃", "#7BE05D", Material.FEATHER);

    private final String glyph;
    private final String color;
    private final Material icon;

    PropertyCategory(String glyph, String color, Material icon) {
        this.glyph = glyph;
        this.color = color;
        this.icon = icon;
    }

    private String key() {
        return "region.property-category." + name().toLowerCase(Locale.ROOT);
    }

    public String label() {
        return Strings.text(key() + ".label");
    }

    public String description() {
        return Strings.text(key() + ".description");
    }

    public String glyph() {
        return glyph;
    }

    public String color() {
        return color;
    }

    public Material icon() {
        return icon;
    }
}
