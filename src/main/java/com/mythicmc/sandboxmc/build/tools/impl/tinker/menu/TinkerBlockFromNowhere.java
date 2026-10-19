package com.mythicmc.sandboxmc.build.tools.impl.tinker.menu;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.menu.patterns.BlockSelectionMenu;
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


public class TinkerBlockFromNowhere implements ChestButton {
    private final ChestMenu parent;

    public TinkerBlockFromNowhere(ChestMenu parent) {
        this.parent = parent;
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        new BlockSelectionMenu(parent, this::pickBlock).display(player);
    }

    private void pickBlock(BuildPlayer player, Block block) {
        player.closeInventory();

        player.msg().send(MsgCat.INVENTORY,
                NamedTextColor.LIGHT_PURPLE, Strings.text("build.tools.impl.tinker.menu.tinker-block-from-nowhere.msg.title"),
                MiniText.mm(Strings.text("build.tools.impl.tinker.menu.tinker-block-from-nowhere.msg.description", "name", TinkeredBlock.getNameMM(block))),
                SoundEvent.ENTITY_ARMADILLO_SCUTE_DROP, Pitch.rng(1.3, 0.25));

        ItemStack item = new TinkeredBlock(block).toItem();
        player.getInventoryExtras().grab(item);
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.tools.impl.tinker.menu.tinker-block-from-nowhere.name"));

        Lore lore = new Lore();
        lore.wrap(Strings.text("build.tools.impl.tinker.menu.tinker-block-from-nowhere.lore.description"));
        lore.addEmpty();
        lore.add(Strings.text("build.tools.impl.tinker.menu.tinker-block-from-nowhere.lore.click"));

        return MenuStack.of(Material.PINK_GLAZED_TERRACOTTA, name, lore);
    }
}
