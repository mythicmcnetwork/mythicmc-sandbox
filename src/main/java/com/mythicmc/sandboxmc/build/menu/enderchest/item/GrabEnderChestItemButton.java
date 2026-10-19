package com.mythicmc.sandboxmc.build.menu.enderchest.item;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.storage.enderchest.EnderChestItem;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;


public class GrabEnderChestItemButton implements ChestButton {
    private final EnderChestItem item;

    public GrabEnderChestItemButton(EnderChestItem item) {
        this.item = item;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);
        copyToInventory(player, item);
    }

    public static void copyToInventory(BuildPlayer player, EnderChestItem item) {
        ItemStack stack = item.getItemStack();
        Component name = item.getName();

        player.playSound(SoundEvent.ENTITY_ARMADILLO_AMBIENT, Pitch.base(1.3).addRand(0.1));
        player.sendPit(NamedTextColor.DARK_PURPLE, Strings.text("build.menu.enderchest.item.grab-ender-chest-item-button.copied-title"),
                MiniText.mm(Strings.text("build.menu.enderchest.item.grab-ender-chest-item-button.copied.prefix")).append(name)
                        .append(MiniText.mm(Strings.text("build.menu.enderchest.item.grab-ender-chest-item-button.copied.suffix"))));

        player.getInventoryExtras().grab(stack);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Lore lore = new Lore();
        lore.add(Strings.text("build.menu.enderchest.item.grab-ender-chest-item-button.lore.cta"));

        return MenuStack.extraLore(item.getItemStack(), lore).build();
    }
}
