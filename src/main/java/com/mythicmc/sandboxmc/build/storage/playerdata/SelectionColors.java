package com.mythicmc.sandboxmc.build.storage.playerdata;

import com.mythicmc.sandboxmc.build.support.ColorUtils;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.util.HSVLike;
import net.minestom.server.color.Color;

import java.util.Random;
import java.util.UUID;

public class SelectionColors {
    private Color noSelection;
    private Color oneSelection;
    private Color fullSelection;

    public SelectionColors(UUID playerId) {
        replaceAll(generate(playerId));
    }

    public SelectionColors(Color noSelection, Color oneSelection, Color fullSelection) {
        this.noSelection = noSelection;
        this.oneSelection = oneSelection;
        this.fullSelection = fullSelection;
    }

    public Color getNoSelection() {
        return noSelection;
    }

    public String getNoSelectionHex() {
        return TextColor.color(noSelection).asHexString();
    }

    public void setNoSelection(Color color) {
        this.noSelection = color;
    }

    public Color getOneSelection() {
        return oneSelection;
    }

    public String getOneSelectionHex() {
        return TextColor.color(oneSelection).asHexString();
    }

    public void setOneSelection(Color color) {
        this.oneSelection = color;
    }

    public Color getFullSelection() {
        return fullSelection;
    }

    public String getFullSelectionHex() {
        return TextColor.color(fullSelection).asHexString();
    }

    public void setFullSelection(Color color) {
        this.fullSelection = color;
    }

    public void replaceAll(SelectionColors newColors) {
        setNoSelection(newColors.noSelection);
        setOneSelection(newColors.oneSelection);
        setFullSelection(newColors.fullSelection);
    }

    public static SelectionColors generate(UUID playerId) {
        Random rand = new Random(playerId.hashCode());
        float h = rand.nextFloat();
        float s = rand.nextFloat(0.84f, 1.0f);
        float v = rand.nextFloat(0.78f, 1.0f);
        return generate(HSVLike.hsvLike(h, s, v));
    }

    public static SelectionColors generate(HSVLike main) {
        float invertH = (main.h() + (2f / 3)) % 1.0f;
        HSVLike invert = HSVLike.hsvLike(invertH, main.s() - 0.015f, main.v() - 0.04f);
        HSVLike pale = HSVLike.hsvLike(main.h(), 0.135f, main.v());

        return new SelectionColors(
                ColorUtils.hsvToColor(pale),
                ColorUtils.hsvToColor(invert),
                ColorUtils.hsvToColor(main));
    }
}
