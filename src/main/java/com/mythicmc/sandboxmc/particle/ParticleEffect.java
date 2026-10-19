package com.mythicmc.sandboxmc.particle;

import com.mythicmc.sandboxmc.core.text.Text;
import net.kyori.adventure.text.Component;
import net.minestom.server.item.Material;

/**
 * A named preset in the {@link ParticleCatalog}: display metadata around a {@link ParticleSpec}. Equipping stores a
 * copy of the spec; the id only finds the preset in menus.
 */
public record ParticleEffect(String id, String displayName, int baseRgb, Material icon, ParticleSpec spec) {

    public String hex() {
        return hex(baseRgb);
    }

    public Component gradientName() {
        return Text.gradient(displayName, hex(lighten(baseRgb, 0.35)), hex(darken(baseRgb, 0.30)));
    }

    private static String hex(int rgb) {
        return String.format("#%06X", rgb & 0xFFFFFF);
    }

    private static int lighten(int rgb, double f) {
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        r = (int) (r + (255 - r) * f);
        g = (int) (g + (255 - g) * f);
        b = (int) (b + (255 - b) * f);
        return (r << 16) | (g << 8) | b;
    }

    private static int darken(int rgb, double f) {
        int r = (int) (((rgb >> 16) & 0xFF) * (1 - f));
        int g = (int) (((rgb >> 8) & 0xFF) * (1 - f));
        int b = (int) ((rgb & 0xFF) * (1 - f));
        return (r << 16) | (g << 8) | b;
    }
}
