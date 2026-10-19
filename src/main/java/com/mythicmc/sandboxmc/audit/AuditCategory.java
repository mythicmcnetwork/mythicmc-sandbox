package com.mythicmc.sandboxmc.audit;

import com.mythicmc.sandboxmc.build.support.EnumQuery;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;
import org.jetbrains.annotations.Nullable;

/**
 * Deliberately few: the same shape as the Sandbox Manager hub, plus World and Staff. No Studio shelf:
 * particle presets and tunes belong to a player's library, not a plot. Each category
 * has a distinct symbol and colour.
 */
public enum AuditCategory {
    SETTINGS("settings", Strings.text("audit.audit-category.settings.label"), "✎", "#FF9E6B", Material.COMPARATOR),

    MEMBERS("members", Strings.text("audit.audit-category.members.label"), "❈", "#9B8BFD", Material.DIAMOND),

    BUILD("build", Strings.text("audit.audit-category.build.label"), "⛏", "#5BC8E8", Material.DIAMOND_PICKAXE),

    CONTENT("content", Strings.text("audit.audit-category.content.label"), "◆", "#54B4F0", Material.PLAYER_HEAD),

    LOGIC("logic", Strings.text("audit.audit-category.logic.label"), "✦", "#EAD94C", Material.COMMAND_BLOCK),

    WORLD("world", Strings.text("audit.audit-category.world.label"), "⬢", "#7BE05D", Material.GRASS_BLOCK),

    /**
     * Also keeps every row whose staff flag is set (anything an admin did in a sandbox that is not
     * theirs). See AuditEvent#inCategory.
     */
    STAFF("staff", Strings.text("audit.audit-category.staff.label"), "❂", "#FF6B6B", Material.NETHERITE_SWORD),

    COMMAND("command", Strings.text("audit.audit-category.command.label"), "❯", "#8FE3FF", Material.PAPER);

    private final String dbKey;
    private final String label;
    private final String symbol;
    private final String colour;
    private final Material icon;

    AuditCategory(String dbKey, String label, String symbol, String colour, Material icon) {
        this.dbKey = dbKey;
        this.label = label;
        this.symbol = symbol;
        this.colour = colour;
        this.icon = icon;
    }

    /** Renaming a constant must not change this. */
    public String dbKey() {
        return dbKey;
    }

    public String label() {
        return label;
    }

    public String symbol() {
        return symbol;
    }

    public String colour() {
        return colour;
    }

    public Material icon() {
        return icon;
    }

    public static final AuditCategory[] VALUES = values();
    private static final EnumQuery<String, AuditCategory> BY_DB_KEY = new EnumQuery<>(VALUES, c -> c.dbKey);

    @Nullable
    public static AuditCategory byDbKey(String key) {
        return BY_DB_KEY.get(key);
    }
}
