package com.mythicmc.sandboxmc.build.support;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.util.HSVLike;
import net.kyori.adventure.util.RGBLike;
import net.minestom.server.color.Color;
import net.minestom.server.item.Material;

import java.util.*;

public final class ColorUtils {
    private ColorUtils() {}

    public static RGBLike closestRGB(RGBLike color, Collection<? extends RGBLike> possibilities) {
        RGBLike closest = possibilities.stream()
                .min(Comparator.comparingDouble(possibility -> computeRgbDistanceSquared(color, possibility)))
                .orElse(null);
        return closest == null ? color : closest;
    }

    public static double computeRgbDistanceSquared(RGBLike a, RGBLike b) {
        double dr = Math.abs(b.red() - a.red());
        double rg = Math.abs(b.green() - a.green());
        double rb = Math.abs(b.blue() - a.blue());
        return dr*dr + rg*rg + rb*rb;
    }

    public static Color hsvToColor(HSVLike hsv) {
        float h = hsv.h() * 360;
        float s = hsv.s();
        float v = hsv.v();

        float r, g, b;

        int i = (int) Math.floor(h / 60.0f) % 6;
        float f = (h / 60.0f) - i;
        float p = v * (1 - s);
        float q = v * (1 - s * f);
        float t = v * (1 - s * (1 - f));

        switch (i) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }

        return new Color(
                Math.round(r * 255),
                Math.round(g * 255),
                Math.round(b * 255)
        );
    }


    public static final Map<Material, RGBLike> CONCRETE_COLORS = new LinkedHashMap<>();
    private static final Map<RGBLike, Material> CONCRETE_COLORS_INVERSE = new HashMap<>();
    static {
        putConcrete(Material.RED_CONCRETE, TextColor.color(123, 28, 26));
        putConcrete(Material.ORANGE_CONCRETE, TextColor.color(213, 91, 16));
        putConcrete(Material.YELLOW_CONCRETE, TextColor.color(235, 172, 29));
        putConcrete(Material.LIME_CONCRETE, TextColor.color(82, 158, 25));
        putConcrete(Material.GREEN_CONCRETE, TextColor.color(59, 76, 27));
        putConcrete(Material.CYAN_CONCRETE, TextColor.color(21, 102, 123));
        putConcrete(Material.LIGHT_BLUE_CONCRETE, TextColor.color(34, 121, 185));
        putConcrete(Material.BLUE_CONCRETE, TextColor.color(36, 35, 126));
        putConcrete(Material.PURPLE_CONCRETE, TextColor.color(86, 24, 139));
        putConcrete(Material.MAGENTA_CONCRETE, TextColor.color(152, 40, 141));
        putConcrete(Material.PINK_CONCRETE, TextColor.color(203, 91, 131));
        putConcrete(Material.BROWN_CONCRETE, TextColor.color(82, 47, 24));
        putConcrete(Material.GRAY_CONCRETE, TextColor.color(42, 46, 49));
        putConcrete(Material.LIGHT_GRAY_CONCRETE, TextColor.color(113, 113, 102));
        putConcrete(Material.WHITE_CONCRETE, TextColor.color(205, 212, 212));
        putConcrete(Material.BLACK_CONCRETE, TextColor.color(6, 5, 8));
    }

    private static void putConcrete(Material material, RGBLike color) {
        CONCRETE_COLORS.put(material, color);
        CONCRETE_COLORS_INVERSE.put(color, material);
    }

    public static Material closestConcrete(RGBLike color) {
        RGBLike closestColor = closestRGB(color, CONCRETE_COLORS.values());
        return CONCRETE_COLORS_INVERSE.get(closestColor);
    }

    public static final EnumMap<BossBar.Color, TextColor> BOSS_BAR_TO_TEXT_COLOR = new EnumMap<>(BossBar.Color.class);
    static {
        BOSS_BAR_TO_TEXT_COLOR.put(BossBar.Color.PINK, NamedTextColor.LIGHT_PURPLE);
        BOSS_BAR_TO_TEXT_COLOR.put(BossBar.Color.BLUE, NamedTextColor.AQUA);
        BOSS_BAR_TO_TEXT_COLOR.put(BossBar.Color.RED, NamedTextColor.RED);
        BOSS_BAR_TO_TEXT_COLOR.put(BossBar.Color.GREEN, NamedTextColor.GREEN);
        BOSS_BAR_TO_TEXT_COLOR.put(BossBar.Color.YELLOW, NamedTextColor.YELLOW);
        BOSS_BAR_TO_TEXT_COLOR.put(BossBar.Color.PURPLE, NamedTextColor.DARK_PURPLE);
        BOSS_BAR_TO_TEXT_COLOR.put(BossBar.Color.WHITE, NamedTextColor.WHITE);
    }
}
