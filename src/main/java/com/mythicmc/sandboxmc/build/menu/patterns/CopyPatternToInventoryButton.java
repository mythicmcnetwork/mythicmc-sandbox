package com.mythicmc.sandboxmc.build.menu.patterns;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.blocks.PatternBlock;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;


public class CopyPatternToInventoryButton implements ChestButton {
    private final CreativePattern pattern;

    public CopyPatternToInventoryButton(CreativePattern pattern) {
        this.pattern = pattern;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        if (!pattern.canBePickedUp()) {
            return;
        }

        BuildPlayer player = BuildPlayer.of(p);

        player.msg().send(MsgCat.INVENTORY,
                NamedTextColor.GREEN, Strings.text("build.menu.patterns.copy-pattern-to-inventory-button.picked-up-title"),
                MiniText.mm(Strings.text("build.menu.patterns.copy-pattern-to-inventory-button.picked-up", "pattern", pattern.labelMM())),
                SoundEvent.BLOCK_BEACON_ACTIVATE, Pitch.rng(1.9, 0.1));

        ItemStack item = new PatternBlock(pattern).toItem();
        player.getInventoryExtras().grab(item);
    }

    @Override
    public ItemStack renderButton(Player player) {
        if (!pattern.canBePickedUp()) {
            return ItemStack.AIR;
        }

        Component name = MiniText.mm(Strings.text("build.menu.patterns.copy-pattern-to-inventory-button.title"));

        Lore lore = new Lore();
        lore.add(MiniText.mm("<dark_gray>" + String.valueOf(pattern.getTypeName())));
        lore.addEmpty();

        lore.add(pattern.lore());
        lore.addEmpty();

        lore.add(Strings.text("build.menu.patterns.copy-pattern-to-inventory-button.lore.cta"));

        return MenuStack.of(Material.COMMAND_BLOCK_MINECART, name, lore);
    }
}
