package com.mythicmc.sandboxmc.build.tools.impl.fill.menu;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.support.BlockFmt;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.tools.impl.fill.FillTool;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.List;


public class FillSelectAirButton implements ChestButton {
    private final FillToolMenu menu;

    public FillSelectAirButton(FillToolMenu menu) {
        this.menu = menu;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        ItemRef itemRef = menu.getItemRef();
        FillTool.Settings settings = menu.getTool().getItemBound(itemRef);
        CreativePattern pattern = settings.getPattern();
        if (pattern instanceof SingleBlockPattern b && b.getBlock() == Block.AIR) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.tools.impl.fill.menu.fill-select-air-button.already-air.title"), MiniText.mm(Strings.text("build.tools.impl.fill.menu.fill-select-air-button.already-air.message")));
            return;
        }

        Block block = Block.AIR;
        boolean edited = menu.getTool().editItemBound(player, itemRef, s -> s.setPattern(new SingleBlockPattern(Block.AIR)));
        if (edited) {
            ToolDataType.ITEM_BOUND.sendMsg(player, MiniText.mm(Strings.text("build.tools.impl.fill.menu.fill-select-air-button.updated", "block", String.valueOf(BlockFmt.getName(block)))),
                    SoundEvent.BLOCK_CHERRY_WOOD_BUTTON_CLICK_OFF, 1);
            player.scheduleNextTick(e -> player.playSound(SoundEvent.ENTITY_COW_HURT, 1.3, 0.3));
            ChestMenuInv.rerender(p);
        }
    }

    @Override
    public ItemStack renderButton(Player p) {
        BuildPlayer player = BuildPlayer.of(p);
        Component name = MiniText.mm(Strings.text("build.tools.impl.fill.menu.fill-select-air-button.title"));

        List<Component> lore = ToolDataType.ITEM_BOUND.lore();
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.fill.menu.fill-select-air-button.lore.description")));
        lore.add(Component.empty());

        Material icon;
        FillTool.Settings settings = menu.getTool().getItemBound(menu.getItemRef());
        CreativePattern pattern = settings.getPattern();
        if (pattern instanceof SingleBlockPattern b && b.getBlock() == Block.AIR) {
            icon = Material.GRAY_DYE;
            lore.add(MiniText.mm(Strings.text("build.tools.impl.fill.menu.fill-select-air-button.lore.already-air")));
        } else {
            icon = Material.MILK_BUCKET;
            lore.add(MiniText.mm(Strings.text("build.tools.impl.fill.menu.fill-select-air-button.lore.click-to-use")));
        }

        return MenuStack.of(icon)
                .name(name)
                .lore(lore)
                .build();
    }
}
