package com.mythicmc.sandboxmc.build.menu.masks;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.masks.ClearMasksCommand;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;


public class ClearMasksButton implements ChestButton {
    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);
        ClearMasksCommand.clearMasks(player);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.menu.masks.clear-masks-button.title"));

        Lore lore = new Lore();
        lore.add(MiniText.mm("<cmd>" + String.valueOf(ClearMasksCommand.LABEL)));
        lore.add("<can_undo>");
        lore.addEmpty();

        lore.wrap(Strings.text("build.menu.masks.clear-masks-button.lore.description"));
        lore.addEmpty();

        lore.add(Strings.text("build.menu.masks.clear-masks-button.lore.cta"));

        return MenuStack.of(Material.TNT, name, lore);
    }
}
