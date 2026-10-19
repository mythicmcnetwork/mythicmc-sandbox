package com.mythicmc.sandboxmc.build.menu.patterns;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.commands.patterns.PatternCommand;
import com.mythicmc.sandboxmc.build.menu.patterns.use.ChoosePatternMenu;
import com.mythicmc.sandboxmc.build.patterns.blocks.PatternBlock;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;


public class PatternSelectionProxy implements ChestButton {
    public static final String ICON = "\uD83C\uDFA8"; // 🎨

    private final ChestMenu parent;

    public PatternSelectionProxy(ChestMenu parent) {
        this.parent = parent;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        new ChoosePatternMenu(parent, (player, pattern) -> {
            ItemStack item = new PatternBlock(pattern).toItem();
            player.getInventoryExtras().grab(item);

            player.msg().send(MsgCat.INVENTORY,
                    NamedTextColor.GREEN, Strings.text("build.menu.patterns.pattern-selection-proxy.picked-up-title"),
                    MiniText.mm(Strings.text("build.menu.patterns.pattern-selection-proxy.picked-up", "pattern", pattern.labelMM())),
                    SoundEvent.BLOCK_BEACON_ACTIVATE, Pitch.rng(1.5, 0.5));
        }).display(p);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.menu.patterns.pattern-selection-proxy.title", "icon", ICON));

        Lore lore = new Lore();
        lore.add(MiniText.mm("<cmd>" + String.valueOf(PatternCommand.LABEL)));
        lore.addEmpty();

        lore.wrap(Strings.text("build.menu.patterns.pattern-selection-proxy.lore.description"));
        lore.addEmpty();
        lore.add(Strings.text("build.menu.patterns.pattern-selection-proxy.lore.cta"));

        return MenuStack.of(Material.PINK_GLAZED_TERRACOTTA, name, lore);
    }
}
