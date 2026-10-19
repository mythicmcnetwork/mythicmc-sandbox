package com.mythicmc.sandboxmc.build.tools.impl.replace.menu.entry;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.tools.impl.replace.menu.ReplacementEntryMenu;
import com.mythicmc.sandboxmc.build.tools.impl.replace.replacementconfig.ReplacementConfig;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;


public class DeleteReplacementEntryButton implements ChestButton {
    private final ReplacementEntryMenu menu;

    public DeleteReplacementEntryButton(ReplacementEntryMenu menu) {
        this.menu = menu;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        if (!shouldDisplay()) {
            return;
        }

        BuildPlayer player = BuildPlayer.of(p);

        Block replacing = menu.getReplacing();
        if (replacing == null) {
            player.sendMessage(MiniText.mm(Strings.text("build.tools.impl.replace.menu.entry.delete-replacement-entry-button.cant-delete")));
            player.closeInventory();
            return;
        }

        ReplacementConfig config = menu.getReplacementConfig();
        boolean exact = menu.isReplaceOnExactState();

        config.remove(replacing, exact);
        menu.setReplacementConfig(player, config);

        menu.getParent().reload().display(player.getPlayer());
    }

    @Override
    public ItemStack renderButton(Player player) {
        if (!shouldDisplay()) {
            return ItemStack.AIR;
        }

        Component name = MiniText.mm(Strings.text("build.tools.impl.replace.menu.entry.delete-replacement-entry-button.title"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.tools.impl.replace.menu.entry.delete-replacement-entry-button.description"));
        lore.addEmpty();
        lore.add(Strings.text("build.tools.impl.replace.menu.entry.delete-replacement-entry-button.click-hint"));

        return MenuStack.of(Material.TNT, name, lore);
    }

    private boolean shouldDisplay() {
        ReplacementConfig config = menu.getParent().getReplacementConfig();
        return config.getAsList().size() > 1;
    }
}
