package com.mythicmc.sandboxmc.house;

import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

/**
 * A small category may sit under more than one browser main (a PvP arena reaches players and builders without being
 * filed twice). OTHER is the honest default: it shows under Everything and promises nothing.
 */
public enum SandboxCategory {

    MINIGAME(Strings.text("house.sandbox-category.minigame.display"), "⚑", Material.TARGET, "#F2A65A",
            Strings.text("house.sandbox-category.minigame.blurb")),
    PVP(Strings.text("house.sandbox-category.pvp.display"), "⚔", Material.IRON_SWORD, "#F55C5C",
            Strings.text("house.sandbox-category.pvp.blurb")),
    PARKOUR(Strings.text("house.sandbox-category.parkour.display"), "⌖", Material.FEATHER, "#54C5EA",
            Strings.text("house.sandbox-category.parkour.blurb")),
    BUILD(Strings.text("house.sandbox-category.build.display"), "⌂", Material.BRICKS, "#fcca56",
            Strings.text("house.sandbox-category.build.blurb")),
    ART(Strings.text("house.sandbox-category.art.display"), "❖", Material.PAINTING, "#4FD6A0",
            Strings.text("house.sandbox-category.art.blurb")),
    SOCIAL(Strings.text("house.sandbox-category.social.display"), "✪", Material.CAMPFIRE, "#9B8BFD",
            Strings.text("house.sandbox-category.social.blurb")),
    ROLEPLAY(Strings.text("house.sandbox-category.roleplay.display"), "☻", Material.PLAYER_HEAD, "#c792ea",
            Strings.text("house.sandbox-category.roleplay.blurb")),
    SHOP(Strings.text("house.sandbox-category.shop.display"), "⌾", Material.EMERALD, "#3DDC84",
            Strings.text("house.sandbox-category.shop.blurb")),
    OTHER(Strings.text("house.sandbox-category.other.display"), "⿻", Material.BUNDLE, "#8ab4f8",
            Strings.text("house.sandbox-category.other.blurb"));

    private final String display;
    private final String symbol;
    private final Material icon;
    private final String color;
    private final String blurb;

    SandboxCategory(String display, String symbol, Material icon, String color, String blurb) {
        this.display = display;
        this.symbol = symbol;
        this.icon = icon;
        this.color = color;
        this.blurb = blurb;
    }

    public String display() {
        return display;
    }

    public String symbol() {
        return symbol;
    }

    public Material icon() {
        return icon;
    }

    public String color() {
        return color;
    }

    public String blurb() {
        return blurb;
    }

    public static SandboxCategory of(String raw) {
        if (raw == null) {
            return OTHER;
        }
        try {
            return valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return OTHER;
        }
    }
}
