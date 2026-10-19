package com.mythicmc.sandboxmc.build.menu.worldadmin.time;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.autoupdate.AutoUpdateButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;


public class CurrentTimeButton implements ChestButton, AutoUpdateButton {
    private long renderedTime = 0;

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);
        p.closeInventory();

        String url = "https://minecraft.wiki/w/Daylight_cycle";
        player.sendPit(NamedTextColor.GREEN, Strings.text("build.menu.worldadmin.time.current-time-button.pit.title"),
                MiniText.mm(Strings.text("build.menu.worldadmin.time.current-time-button.pit.message"))
                .hoverEvent(MiniText.mm("<yellow>" + String.valueOf(url)))
                .clickEvent(ClickEvent.openUrl(url)));
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.menu.worldadmin.time.current-time-button.title"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.menu.worldadmin.time.current-time-button.lore.body"));
        lore.addEmpty();

        this.renderedTime = player.getInstance().getTime();
        lore.add(MiniText.mm(Strings.text("build.menu.worldadmin.time.current-time-button.lore.current", "time", renderedTime % 24_000)));
        lore.addEmpty();

        lore.add(Strings.text("build.menu.worldadmin.time.current-time-button.lore.click"));

        return MenuStack.of(Material.CLOCK, name, lore);
    }

    @Override
    public boolean shouldRerender(Player player) {
        return player.getInstance().getTime() != renderedTime;
    }
}
