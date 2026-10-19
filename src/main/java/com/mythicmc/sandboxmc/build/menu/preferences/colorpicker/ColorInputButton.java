package com.mythicmc.sandboxmc.build.menu.preferences.colorpicker;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.util.RGBLike;
import net.minestom.server.color.Color;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.function.BiConsumer;


public class ColorInputButton implements ChestButton {
    private final ChestMenu menuItsIn;
    private final BiConsumer<BuildPlayer, RGBLike> onPickColor;

    public ColorInputButton(ChestMenu menuItsIn, BiConsumer<BuildPlayer, RGBLike> onPickColor) {
        this.menuItsIn = menuItsIn;
        this.onPickColor = onPickColor;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);
        String[] inputLines = SignUX.inputLines(Strings.text("build.menu.preferences.colorpicker.color-input-button.sign-prompt-hex"),
                Strings.text("build.menu.preferences.colorpicker.color-input-button.sign-prompt-rgb"));
        SignUX.display(player.getPlayer(), inputLines, inputs -> {
            Color color;
            try {
                color = parseColor(inputs[0]);
            } catch (Throwable t) {
                player.playSound(SoundEvent.ENTITY_ALLAY_HURT, 1.8f);
                player.sendPit(NamedTextColor.RED, Strings.text("build.menu.preferences.colorpicker.color-input-button.invalid-title"),
                        MiniText.mm(Strings.text("build.menu.preferences.colorpicker.color-input-button.invalid-message")));
                menuItsIn.display(player.getPlayer());
                return;
            }

            onPickColor.accept(player, color);
        });
    }

    private static Color parseColor(String input) throws Exception {
        if (input.contains(",")) {
            String[] splits = input.split(",");
            if (splits.length != 3) throw new RuntimeException("Need 3 parts in color");
            int red = Integer.parseUnsignedInt(splits[0]);
            int green = Integer.parseUnsignedInt(splits[1]);
            int blue = Integer.parseUnsignedInt(splits[2]);
            return new Color(red, green, blue);
        } else {
            input = input.replace("#", "").trim();
            int colorInt = Integer.parseInt(input, 16);
            return new Color(colorInt);
        }
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.menu.preferences.colorpicker.color-input-button.title"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.menu.preferences.colorpicker.color-input-button.lore.body"));
        lore.addEmpty();
        lore.add(Strings.text("build.menu.preferences.colorpicker.color-input-button.lore.click"));

        return MenuStack.of(Material.MANGROVE_SIGN, name, lore);
    }
}
