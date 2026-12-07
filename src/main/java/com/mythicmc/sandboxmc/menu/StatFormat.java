package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.engine.stat.StatServiceImpl;
import net.minestom.server.item.Material;

final class StatFormat {

    private static final Material[] ICONS = {
            Material.SLIME_BALL, Material.EMERALD, Material.GOLD_NUGGET, Material.AMETHYST_SHARD,
            Material.LAPIS_LAZULI, Material.REDSTONE, Material.GLOWSTONE_DUST, Material.COPPER_INGOT,
            Material.HONEYCOMB, Material.QUARTZ, Material.PRISMARINE_CRYSTALS, Material.NETHER_WART
    };

    private StatFormat() {
    }

    static String format(double value) {
        return StatServiceImpl.format(value);
    }

    static Material icon(String key) {
        return ICONS[Math.floorMod(key.hashCode(), ICONS.length)];
    }
}
