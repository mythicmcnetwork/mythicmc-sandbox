package com.mythicmc.sandboxmc.build.masks.menu.material;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.support.ArmorFamily;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.masks.MaskItem;
import com.mythicmc.sandboxmc.build.masks.menu.EditMaskItemMenu;
import com.mythicmc.sandboxmc.build.menu.preferences.colorpicker.ColorPickerMenu;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.minestom.server.color.Color;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;


public class MaskItemColorButton implements ChestButton {
    private final EditMaskItemMenu menu;

    public MaskItemColorButton(EditMaskItemMenu menu) {
        this.menu = menu;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);
        if (!canEditColor(menu.getMaskItem())) {
            return;
        }

        new ColorPickerMenu(menu, Strings.text("build.masks.menu.material.mask-item-color-button.picker-title"), (_, rgb) -> {
            MaskItem edited = menu.getMaskItem().withArmorColor(new Color(rgb));
            menu.updateMaskAndDisplay(player, edited);

            player.playSound(SoundEvent.ENTITY_GENERIC_SPLASH, Pitch.rng(1.6, 0.2));
            player.sendPit(TextColor.color(rgb), Strings.text("build.masks.menu.material.mask-item-color-button.updated-title"), MiniText.mm(Strings.text("build.masks.menu.material.mask-item-color-button.updated")));
        }).display(player.getPlayer());
    }

    @Override
    public ItemStack renderButton(Player player) {
        MaskItem maskItem = menu.getMaskItem();
        if (!canEditColor(maskItem)) {
            return ItemStack.AIR;
        }

        Component name = MiniText.mm(Strings.text("build.masks.menu.material.mask-item-color-button.title"));

        Lore lore = new Lore();
        lore.add(Strings.text("build.masks.menu.material.mask-item-color-button.lore.header"));
        lore.addEmpty();
        lore.wrap(Strings.text("build.masks.menu.material.mask-item-color-button.lore.description"));
        lore.addEmpty();
        lore.add(Strings.text("build.masks.menu.material.mask-item-color-button.lore.cta"));

        return MenuStack.of(Material.MUSIC_DISC_PRECIPICE, name, lore);
    }

    private static boolean canEditColor(MaskItem maskItem) {
        ArmorFamily armorFamily = ArmorFamily.get(maskItem.getMaterial());
        return armorFamily == ArmorFamily.LEATHER;
    }
}
