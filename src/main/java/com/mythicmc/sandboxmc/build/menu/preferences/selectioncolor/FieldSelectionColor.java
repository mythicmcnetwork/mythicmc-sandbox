package com.mythicmc.sandboxmc.build.menu.preferences.selectioncolor;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.menu.preferences.colorpicker.ColorPickerMenu;
import com.mythicmc.sandboxmc.build.storage.playerdata.SelectionColors;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.color.Color;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.function.BiConsumer;
import java.util.function.Function;


public class FieldSelectionColor implements ChestButton {
    private final ChestMenu parent;

    private final String fieldLabel;
    private final Material icon;
    private final Function<SelectionColors, Color> get;
    private final BiConsumer<Color, SelectionColors> set;

    public FieldSelectionColor(
            ChestMenu parent,
            String fieldLabel, Material icon,
            Function<SelectionColors, Color> get,
            BiConsumer<Color, SelectionColors> set) {
        this.parent = parent;
        this.fieldLabel = fieldLabel;
        this.icon = icon;
        this.get = get;
        this.set = set;
    }


    @Override
    public void clickButton(Player p, ButtonClick click) {
        new ColorPickerMenu(parent, Strings.text("build.menu.preferences.selectioncolor.field-selection-color.label", "field", fieldLabel), (kp, color) -> {
            BuildPlayer player = kp;
            SelectionColors selectionColors = player.getCreativeStorage().getSelectionColors();
            set.accept(new Color(color), selectionColors);

            player.playSound(SoundEvent.ENTITY_AXOLOTL_SPLASH, 1.3f);
            player.sendPit(net.kyori.adventure.text.format.TextColor.color(color), Strings.text("build.menu.preferences.selectioncolor.field-selection-color.pit.title"),
                    MiniText.mm(Strings.text("build.menu.preferences.selectioncolor.field-selection-color.pit.message", "field", fieldLabel.toLowerCase())));
            parent.display(p);
        }).display(p);
    }

    @Override
    public ItemStack renderButton(Player p) {
        Component name = MiniText.mm("<title>" + String.valueOf(fieldLabel));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.menu.preferences.selectioncolor.field-selection-color.lore.body"));
        lore.addEmpty();

        BuildPlayer player = BuildPlayer.of(p);
        Color color = get.apply(player.getCreativeStorage().getSelectionColors());
        String hex = TextColor.color(color).asHexString();
        lore.add(MiniText.mm(Strings.text("build.menu.preferences.selectioncolor.field-selection-color.lore.current", "hex", hex)));
        lore.addEmpty();

        lore.add(Strings.text("build.menu.preferences.selectioncolor.field-selection-color.lore.click"));

        return MenuStack.of(icon, name, lore);
    }
}
