package com.mythicmc.sandboxmc.build.tools.impl.replace.menu.entry;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.menu.patterns.BlockSelectionMenu;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.tools.impl.replace.menu.ReplacementEntryMenu;
import com.mythicmc.sandboxmc.build.tools.impl.replace.replacementconfig.ReplacementConfig;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.TinkeredBlock;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;


public class ReplacingButton implements ChestButton {
    private final ReplacementEntryMenu menu;

    public ReplacingButton(ReplacementEntryMenu menu) {
        this.menu = menu;
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        new BlockSelectionMenu(menu, this::onSelectBlock).display(player);
    }

    private void onSelectBlock(BuildPlayer player, Block block) {
        ReplacementConfig replacementConfig = menu.getReplacementConfig();
        CreativePattern existing = replacementConfig.get(block);
        if (existing != null) {
            player.playSound(SoundEvent.ENTITY_VILLAGER_NO, 1.2f);
            player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.replace.menu.entry.replacing-button.already-exists.title"), MiniText.mm(Strings.text("build.tools.impl.replace.menu.entry.replacing-button.already-exists.message")));
            menu.display(player.getPlayer());
            return;
        }

        menu.setReplacing(block);
        menu.display(player.getPlayer());
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.tools.impl.replace.menu.entry.replacing-button.title"));
        Lore lore = new Lore();

        Block replacing = menu.getReplacing();
        if (replacing == null) {
            lore.wrap(Strings.text("build.tools.impl.replace.menu.entry.replacing-button.no-block.description"));
            lore.addEmpty();
            lore.add(Strings.text("build.tools.impl.replace.menu.entry.replacing-button.no-block.click-hint"));
            return MenuStack.of(Material.MAGMA_CREAM, name, lore);
        }

        TinkeredBlock tinkered = new TinkeredBlock(replacing, menu.isReplaceOnExactState());

        lore.addEmpty();
        lore.add(MiniText.mm(Strings.text("build.tools.impl.replace.menu.entry.replacing-button.block", "block", String.valueOf(tinkered.getNameMM()))));
        if (menu.isReplaceOnExactState()) {
            lore.add(tinkered.propertiesLore());
        }

        lore.addEmpty();
        lore.add(Strings.text("build.tools.impl.replace.menu.entry.replacing-button.switch-hint"));

        Material icon = replacing.registry().material();
        icon = icon == null ? Material.MAGMA_CREAM : icon;

        return MenuStack.of(icon, name, lore);
    }
}
