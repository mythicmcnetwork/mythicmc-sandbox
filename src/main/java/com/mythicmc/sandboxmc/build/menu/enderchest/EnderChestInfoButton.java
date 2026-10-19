package com.mythicmc.sandboxmc.build.menu.enderchest;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.enderchest.EnderChestCommand;
import com.mythicmc.sandboxmc.build.commands.enderchest.EnderChestSaveCommand;
import com.mythicmc.sandboxmc.build.storage.enderchest.EnderChestStorage;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;


public class EnderChestInfoButton implements ChestButton {
    private final BuildPlayer player;

    public EnderChestInfoButton(BuildPlayer player) {
        this.player = player;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {

    }

    @Override
    public ItemStack renderButton(Player p) {
        Component name = MiniText.mm(Strings.text("build.menu.enderchest.ender-chest-info-button.title"));

        Lore lore = new Lore();
        lore.add(MiniText.mm(Strings.text("build.menu.enderchest.ender-chest-info-button.lore.header")));
        lore.addEmpty();

        int have = player.getEnderChest().getItems().size();
        int limit = EnderChestStorage.ITEMS_LIMIT;

        lore.wrap(Strings.text("build.menu.enderchest.ender-chest-info-button.lore.count", "have", have, "limit", limit));
        lore.addEmpty();
        lore.add(MiniText.mm(Strings.text("build.menu.enderchest.ender-chest-info-button.lore.adding-items-title")));
        lore.add(MiniText.mm(Strings.text("build.menu.enderchest.ender-chest-info-button.lore.adding-items.click")));

        String command = ("/" + String.valueOf(EnderChestCommand.ONE) + " " + String.valueOf(EnderChestSaveCommand.LABEL));
        lore.add(MiniText.mm(Strings.text("build.menu.enderchest.ender-chest-info-button.lore.adding-items.use-command", "command", command)));

        return MenuStack.of(Material.BOOK, name, lore);
    }
}
