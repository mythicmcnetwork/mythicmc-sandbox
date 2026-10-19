package com.mythicmc.sandboxmc.build.menu.history.actions;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.history.RedoCommand;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;


public class RedoButton implements ChestButton {
    @Override
    public void clickButton(Player player, ButtonClick click) {
        RedoCommand.redo(BuildPlayer.of(player));
        ChestMenuInv.rerender(player);
    }

    @Override
    public ItemStack renderButton(Player p) {
        BuildPlayer player = BuildPlayer.of(p);

        Component name = MiniText.mm(Strings.text("build.menu.history.actions.redo-button.title"));

        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.addAll(MiniText.wrap(Strings.text("build.menu.history.actions.redo-button.lore.description")));
        lore.add(Component.empty());

        Material icon;
        if (player.getHistory().getFuture().isEmpty()) {
            icon = Material.GRAY_DYE;
            lore.add(MiniText.mm(Strings.text("build.menu.history.actions.redo-button.lore.nothing")));
        } else {
            icon = Material.BEEF;
            lore.add(MiniText.mm(Strings.text("build.menu.history.actions.redo-button.lore.cta")));
        }

        return MenuStack.of(icon).name(name).lore(lore).build();
    }
}
