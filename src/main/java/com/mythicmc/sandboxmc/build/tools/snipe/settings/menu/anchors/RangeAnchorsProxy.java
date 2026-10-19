package com.mythicmc.sandboxmc.build.tools.snipe.settings.menu.anchors;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;


public class RangeAnchorsProxy implements ChestButton {
    private final ChestMenu parent;

    public RangeAnchorsProxy(ChestMenu parent) {
        this.parent = parent;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);
        new RangeAnchorsMenu(parent, player).display(player.getPlayer());
    }

    @Override
    public ItemStack renderButton(Player p) {
        BuildPlayer player = BuildPlayer.of(p);

        Component name = MiniText.mm(Strings.text("build.tools.snipe.settings.menu.anchors.range-anchors-proxy.title"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.tools.snipe.settings.menu.anchors.range-anchors-proxy.description"));
        lore.addEmpty();
        lore.wrap(Strings.text("build.tools.snipe.settings.menu.anchors.range-anchors-proxy.q-hint"));
        lore.add(Strings.text("build.tools.snipe.settings.menu.anchors.range-anchors-proxy.ctrl-q-hint"));
        lore.addEmpty();

        lore.add(Strings.text("build.tools.snipe.settings.menu.anchors.range-anchors-proxy.ranges-label"));
        List<Double> anchors = player.getCreativeStorage().getSnipe().getRangeAnchors();
        for (int i = 0; i < anchors.size(); i++) {
            double anchor = anchors.get(i);
            lore.add(MiniText.mm(Strings.text("build.tools.snipe.settings.menu.anchors.range-anchors-proxy.anchor-row",
                    "index", i + 1, "value", NumberFmt.NO_DECIMAL.format(anchor))));
        }

        lore.addEmpty();
        lore.add(Strings.text("build.tools.snipe.settings.menu.anchors.range-anchors-proxy.cta"));

        return MenuStack.of(Material.ANVIL, name, lore);
    }
}
