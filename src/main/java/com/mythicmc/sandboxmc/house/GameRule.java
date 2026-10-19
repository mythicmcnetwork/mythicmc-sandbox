package com.mythicmc.sandboxmc.house;

import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

/** key is stored in gamerules.json and never renamed. */
public enum GameRule {

    FALL_DAMAGE("fall_damage", Strings.text("house.game-rule.fall-damage.label"), Material.FEATHER, true,
            Strings.text("house.game-rule.fall-damage.description")),

    LOSE_HUNGER("lose_hunger", Strings.text("house.game-rule.lose-hunger.label"), Material.ROTTEN_FLESH, false,
            Strings.text("house.game-rule.lose-hunger.description")),

    LOSE_HEALTH("lose_health", Strings.text("house.game-rule.lose-health.label"), Material.WITHER_ROSE, false,
            Strings.text("house.game-rule.lose-health.description")),

    LOCK_TIME("lock_time", Strings.text("house.game-rule.lock-time.label"), Material.CLOCK, false,
            Strings.text("house.game-rule.lock-time.description")),

    /**
     * Off freezes neighbour updates and fluid ticks so a build stays as placed. Enforced by BoundedInstanceContainer
     * and GameRuleService.
     */
    BLOCK_UPDATES("block_updates", Strings.text("house.game-rule.block-updates.label"), Material.OBSERVER, true,
            Strings.text("house.game-rule.block-updates.description")),

    /** Off stops circuits, pistons and powered doors; clicks still click. Enforced by block/redstone/Redstone. */
    REDSTONE("redstone", Strings.text("house.game-rule.redstone.label"), Material.REDSTONE, true,
            Strings.text("house.game-rule.redstone.description"));

    private final String key;
    private final String label;
    private final Material icon;
    private final boolean defaultEnabled;
    private final String description;

    GameRule(String key, String label, Material icon, boolean defaultEnabled, String description) {
        this.key = key;
        this.label = label;
        this.icon = icon;
        this.defaultEnabled = defaultEnabled;
        this.description = description;
    }

    public String key() {
        return key;
    }

    public String label() {
        return label;
    }

    public Material icon() {
        return icon;
    }

    public boolean defaultEnabled() {
        return defaultEnabled;
    }

    public String description() {
        return description;
    }

    public static GameRule fromKey(String key) {
        for (GameRule rule : values()) {
            if (rule.key.equals(key)) {
                return rule;
            }
        }
        return null;
    }
}
