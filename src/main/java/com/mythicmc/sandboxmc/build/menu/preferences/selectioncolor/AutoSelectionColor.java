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
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;


public class AutoSelectionColor implements ChestButton {
    private final ChestMenu parent;

    public AutoSelectionColor(ChestMenu parent) {
        this.parent = parent;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        new ColorPickerMenu(parent, Strings.text("build.menu.preferences.selectioncolor.auto-selection-color.label"), (kp, main) -> {
            BuildPlayer player = kp;

            SelectionColors generated = SelectionColors.generate(main.asHSV());
            String noSelectionHex = generated.getNoSelectionHex();

            player.getCreativeStorage().getSelectionColors().replaceAll(generated);

            player.playSound(SoundEvent.ENTITY_AXOLOTL_SPLASH, 0.9f);
            player.sendPit(net.kyori.adventure.text.format.TextColor.color(main), Strings.text("build.menu.preferences.selectioncolor.auto-selection-color.pit.title"),
                    MiniText.mm("<" + String.valueOf(noSelectionHex) + ">" + Strings.text("build.menu.preferences.selectioncolor.auto-selection-color.pit.message")));
            parent.display(p);
        }).display(p);
    }

    @Override
    public ItemStack renderButton(Player p) {
        BuildPlayer player = BuildPlayer.of(p);
        SelectionColors selectionColors = player.getCreativeStorage().getSelectionColors();

        Component name = MiniText.mm(Strings.text("build.menu.preferences.selectioncolor.auto-selection-color.title"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.menu.preferences.selectioncolor.auto-selection-color.lore.body"));
        lore.addEmpty();
        lore.add(MiniText.mm(Strings.text("build.menu.preferences.selectioncolor.auto-selection-color.lore.no", "hex", selectionColors.getNoSelectionHex())));
        lore.add(MiniText.mm(Strings.text("build.menu.preferences.selectioncolor.auto-selection-color.lore.one", "hex", selectionColors.getOneSelectionHex())));
        lore.add(MiniText.mm(Strings.text("build.menu.preferences.selectioncolor.auto-selection-color.lore.full", "hex", selectionColors.getFullSelectionHex())));
        lore.addEmpty();
        lore.add(Strings.text("build.menu.preferences.selectioncolor.auto-selection-color.lore.click"));

        return MenuStack.of(Material.RIB_ARMOR_TRIM_SMITHING_TEMPLATE, name, lore);
    }
}
