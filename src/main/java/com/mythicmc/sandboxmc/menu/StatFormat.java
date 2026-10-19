package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.engine.stat.StatServiceImpl;
import net.minestom.server.item.Material;

public final class StatFormat {

    private static final Material[] ICONS = {
            Material.SLIME_BALL, Material.EMERALD, Material.GOLD_NUGGET, Material.AMETHYST_SHARD,
            Material.LAPIS_LAZULI, Material.REDSTONE, Material.GLOWSTONE_DUST, Material.COPPER_INGOT,
            Material.HONEYCOMB, Material.QUARTZ, Material.PRISMARINE_CRYSTALS, Material.NETHER_WART
    };

    private StatFormat() {
    }

    public static String format(double value) {
        return StatServiceImpl.format(value);
    }

    public static Material icon(String key) {
        int h = Math.floorMod(key == null ? 0 : key.hashCode(), ICONS.length);
        return ICONS[h];
    }

    public static String rankColor(int rank) {
        return switch (rank) {
            case 1 -> Style.STAR;
            case 2 -> "#d8d8d8";
            case 3 -> "#cd7f32";
            default -> Style.LORE;
        };
    }

    public static String rankLabel(int rank) {
        return rankColor(rank) + "#" + rank;
    }
}
