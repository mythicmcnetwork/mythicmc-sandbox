package com.mythicmc.sandboxmc.build.menu.enderchest.item;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.menu.CreativeMainMenu;
import com.mythicmc.sandboxmc.build.menu.enderchest.EnderChestMenu;
import com.mythicmc.sandboxmc.build.storage.enderchest.EnderChestItem;
import com.mythicmc.sandboxmc.build.storage.enderchest.EnderChestStorage;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;


public class DeleteEnderChestItemButton implements ChestButton {
    private final EnderChestItem item;

    public DeleteEnderChestItemButton(EnderChestItem item) {
        this.item = item;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        Component name = item.getName();
        player.playSound(SoundEvent.ENTITY_DRAGON_FIREBALL_EXPLODE, 1.9f, 0.35f);
        player.sendPit(NamedTextColor.RED, Strings.text("build.menu.enderchest.item.delete-ender-chest-item-button.deleted-title"),
                MiniText.mm(Strings.text("build.menu.enderchest.item.delete-ender-chest-item-button.deleted.prefix")).append(name)
                        .append(MiniText.mm(Strings.text("build.menu.enderchest.item.delete-ender-chest-item-button.deleted.suffix"))));

        EnderChestStorage echest = player.getEnderChest();
        if (!echest.checkActionCooldown()) {
            return;
        }

        echest.delete(item);

        CreativeMainMenu mainMenu = new CreativeMainMenu(player);
        new EnderChestMenu(mainMenu, player).display(player.getPlayer());
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.menu.enderchest.item.delete-ender-chest-item-button.title"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.menu.enderchest.item.delete-ender-chest-item-button.lore.description"));
        lore.addEmpty();
        lore.add(MiniText.mm(Strings.text("build.menu.enderchest.item.delete-ender-chest-item-button.lore.cta")));

        return MenuStack.of(Material.TNT, name, lore);
    }
}
