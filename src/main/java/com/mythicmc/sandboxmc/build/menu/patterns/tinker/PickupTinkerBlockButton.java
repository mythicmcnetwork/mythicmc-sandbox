package com.mythicmc.sandboxmc.build.menu.patterns.tinker;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.TinkeredBlock;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.List;


public class PickupTinkerBlockButton implements ChestButton {
    private final TinkerBlockMenu menu;

    public PickupTinkerBlockButton(TinkerBlockMenu menu) {
        this.menu = menu;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);
        Block block = menu.generateTinkeredBlock();

        player.msg().send(MsgCat.INVENTORY,
                NamedTextColor.GREEN, Strings.text("build.menu.patterns.tinker.pickup-tinker-block-button.picked-up-title"),
                MiniText.mm(Strings.text("build.menu.patterns.tinker.pickup-tinker-block-button.picked-up", "block", TinkeredBlock.getNameMM(block))),
                SoundEvent.ENTITY_ARMADILLO_BRUSH, Pitch.rng(1.5, 0.2));

        ItemStack item = new TinkeredBlock(block).toItem();
        player.getInventoryExtras().grab(item);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.menu.patterns.tinker.pickup-tinker-block-button.title"));

        Block block = menu.generateTinkeredBlock();

        Lore lore = new Lore();
        if (block == block.defaultState()) {
            lore.add(Strings.text("build.menu.patterns.tinker.pickup-tinker-block-button.lore.default-state"));
        } else {
            lore.add(Strings.text("build.menu.patterns.tinker.pickup-tinker-block-button.lore.tinkered"));
        }
        lore.addEmpty();
        lore.add(MiniText.mm(Strings.text("build.menu.patterns.tinker.pickup-tinker-block-button.lore.block", "block", TinkeredBlock.getNameMM(block))));

        if (block != block.defaultState()) {
            List<String> propertyKeys = TinkeredBlock.propertyOptions(block).keySet().stream().sorted().toList();
            propertyKeys.forEach(key -> {
                String value = block.getProperty(key);
                lore.add(MiniText.mm("<title>" + String.valueOf(key) + ": <white>" + String.valueOf(value)));
            });
        }

        lore.addEmpty();
        lore.add(Strings.text("build.menu.patterns.tinker.pickup-tinker-block-button.lore.cta"));

        return MenuStack.of(Material.HOPPER_MINECART, name, lore);
    }
}
