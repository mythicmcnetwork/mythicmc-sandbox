package com.mythicmc.sandboxmc.build.menu.preferences.colorpicker;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.build.support.RGBHeads;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.util.RGBLike;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;


public class ColorPickerMenu extends ChestMenu {
    private final ChestMenu parent;
    private final BiConsumer<BuildPlayer, RGBLike> onPickColor;

    public ColorPickerMenu(ChestMenu parent, String label, BiConsumer<BuildPlayer, RGBLike> onPickColor) {
        super(Strings.text("build.menu.preferences.colorpicker.color-picker-menu.title"));
        this.parent = parent;
        this.onPickColor = onPickColor;

        setTitleFunction(p -> MiniText.mm(String.valueOf(label) + Strings.text("build.menu.preferences.colorpicker.color-picker-menu.title-suffix")));
    }

    @Override
    protected void registerButtons() {
        List<? extends ChestButton> buttons = HARDCODED_COLORS.stream().map(color -> {
            return new ChestButton() {
                public void clickButton(Player player, ButtonClick click) {
                    onPickColor.accept(BuildPlayer.of(player), color);
                }

                public ItemStack renderButton(Player player) {
                    String hex = color.asHexString();
                    Component name = MiniText.mm("<" + String.valueOf(hex) + ">" + String.valueOf(InputFmt.CLICK) + Strings.text("build.menu.preferences.colorpicker.color-picker-menu.swatch-click"));
                    return RGBHeads.getClosestHead(color).name(name).build();
                }
            };
        }).toList();
        ChestLayouts.INSIDE.distribute(buttons, this::reg);

        reg(size.bottomCenter() - 9, new ColorInputButton(this, onPickColor));

        reg().goBack(parent);
    }

    private static final List<TextColor> HARDCODED_COLORS = Arrays.asList(
            TextColor.color(255, 0, 0),
            TextColor.color(255, 63, 0),
            TextColor.color(255, 127, 0),
            TextColor.color(255, 191, 0),
            TextColor.color(255, 255, 0),
            TextColor.color(191, 255, 0),
            TextColor.color(127, 255, 0),
            TextColor.color(0, 255, 0),
            TextColor.color(0, 255, 63),
            TextColor.color(0, 255, 127),
            TextColor.color(0, 255, 191),
            TextColor.color(0, 255, 255),
            TextColor.color(0, 191, 255),
            TextColor.color(0, 127, 255),
            TextColor.color(0, 63, 255),
            TextColor.color(0, 0, 255),
            TextColor.color(63, 0, 255),
            TextColor.color(127, 0, 255),
            TextColor.color(191, 0, 255),
            TextColor.color(255, 0, 255),
            TextColor.color(255, 0, 127)
    );

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.WORLDEDIT);
    }
}
