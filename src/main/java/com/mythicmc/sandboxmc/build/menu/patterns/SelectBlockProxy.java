package com.mythicmc.sandboxmc.build.menu.patterns;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.support.BlockFmt;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.menu.patterns.tinker.TinkerBlockMenu;
import com.mythicmc.sandboxmc.build.menu.util.CreativeConsumer;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;


public class SelectBlockProxy implements ChestButton {
    private final ChestMenu parent;
    private final CreativeConsumer<Block> onSelect;
    private final Block block;

    public SelectBlockProxy(ChestMenu parent, CreativeConsumer<Block> onSelect, Block block) {
        this.parent = parent;
        this.onSelect = onSelect;
        this.block = block;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);
        boolean hasProperties = !block.properties().isEmpty();
        if (click.isRightClick() && hasProperties) {
            new TinkerBlockMenu(parent, block).withOnComplete(onSelect).display(p);
        } else {
            onSelect.accept(player, block);
        }
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm("<title>" + String.valueOf(BlockFmt.getName(block)));

        Lore lore = new Lore();
        lore.add(MiniText.mm(Strings.text("build.menu.patterns.select-block-proxy.lore.id", "id", block.key().value())));
        lore.addEmpty();

        if (block.properties().isEmpty()) {
            lore.add(Strings.text("build.menu.patterns.select-block-proxy.lore.pick"));
        } else {
            lore.add(Strings.text("build.menu.patterns.select-block-proxy.lore.tinker"));
            lore.add(Strings.text("build.menu.patterns.select-block-proxy.lore.pick-left"));
        }

        Material icon = block.registry().material();
        if (icon == null) {
            icon = Material.BEDROCK;
        }

        return MenuStack.of(icon, name, lore);
    }
}
