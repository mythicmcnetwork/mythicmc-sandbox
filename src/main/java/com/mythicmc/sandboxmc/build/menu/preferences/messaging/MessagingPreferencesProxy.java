package com.mythicmc.sandboxmc.build.menu.preferences.messaging;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;


public class MessagingPreferencesProxy implements ChestButton {
    public static final String ICON = "\uD83D\uDCAC"; // 💬

    private final ChestMenu parent;

    public MessagingPreferencesProxy(ChestMenu parent) {
        this.parent = parent;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);
        new MessagingPreferencesMenu(parent, player).display(player.getPlayer());
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm("<yellow>" + String.valueOf(ICON) + Strings.text("build.menu.preferences.messaging.messaging-preferences-proxy.title"));

        Lore lore = new Lore();
        lore.add(ToolDataType.PLAYER_BOUND.getLoreSubtitle());
        lore.addEmpty();

        lore.wrap(Strings.text("build.menu.preferences.messaging.messaging-preferences-proxy.lore.body"));
        lore.addEmpty();

        lore.add(Strings.text("build.menu.preferences.messaging.messaging-preferences-proxy.lore.click"));

        return MenuStack.of(Material.BOOK, name, lore);
    }
}
