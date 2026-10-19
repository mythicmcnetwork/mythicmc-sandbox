package com.mythicmc.sandboxmc.build.tools.impl.selection.pusher.menu;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.signui.input.SignUXNumberInput;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.tools.impl.selection.pusher.SelectionPusherTool;
import com.mythicmc.sandboxmc.build.tools.menus.ItemRef;
import com.mythicmc.sandboxmc.build.tools.menus.ToolDataType;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.List;


public class SelectionPushDistanceButton implements ChestButton {
    private final SelectionPusherTool tool;
    private final ItemRef itemRef;

    private final int slot;

    public static final int MIN = 1;
    public static final int MAX = 256;

    public SelectionPushDistanceButton(SelectionPusherTool tool, ItemRef itemRef, int slot) {
        this.tool = tool;
        this.itemRef = itemRef;
        this.slot = slot;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);

        int current = tool.getItemBound(itemRef).blocks;
        if (current != 1 && click.isRightClick()) {
            tool.editItemBound(player, itemRef, s -> s.blocks = 1);

            ToolDataType.ITEM_BOUND.sendMsg(player,
                    MiniText.mm(Strings.text("build.tools.impl.selection.pusher.menu.selection-push-distance-button.updated", "count", NumberFmt.NO_DECIMAL.format(1))),
                    SoundEvent.BLOCK_NOTE_BLOCK_BANJO, 1);
            ChestMenuInv.rerenderButton(slot, p);
            return;
        }

        int min = MIN;
        int max = MAX;
        String[] displayLines = SignUX.inputLines(Strings.text("build.tools.impl.selection.pusher.menu.selection-push-distance-button.prompt-title"), min, max);
        SignUX.display(p, displayLines, new SignUXNumberInput().bounds(min, max).build(p, input -> {
            tool.editItemBound(player, itemRef, s -> s.blocks = input.intValue());

            ToolDataType.ITEM_BOUND.sendMsg(player,
                    MiniText.mm(Strings.text("build.tools.impl.selection.pusher.menu.selection-push-distance-button.updated", "count", NumberFmt.NO_DECIMAL.format(input))),
                    SoundEvent.BLOCK_NOTE_BLOCK_PLING, Pitch.range(input, min, 32));
        }));
    }

    @Override
    public ItemStack renderButton(Player player) {
        Component name = MiniText.mm(Strings.text("build.tools.impl.selection.pusher.menu.selection-push-distance-button.title"));

        List<Component> lore = ToolDataType.ITEM_BOUND.lore();
        lore.addAll(MiniText.wrap(Strings.text("build.tools.impl.selection.pusher.menu.selection-push-distance-button.lore")));
        lore.add(Component.empty());

        int blocks = tool.getItemBound(itemRef).blocks;
        Component msg = blocks == 1
                ? MiniText.mm(Strings.text("build.tools.impl.selection.pusher.menu.selection-push-distance-button.moving.one", "count", NumberFmt.NO_DECIMAL.format(blocks)))
                : MiniText.mm(Strings.text("build.tools.impl.selection.pusher.menu.selection-push-distance-button.moving.many", "count", NumberFmt.NO_DECIMAL.format(blocks)));
        lore.add(msg);
        lore.add(Component.empty());

        if (blocks == 1) {
            lore.add(MiniText.mm(Strings.text("build.tools.impl.selection.pusher.menu.selection-push-distance-button.cta-edit")));
        } else {
            lore.add(MiniText.mm(Strings.text("build.tools.impl.selection.pusher.menu.selection-push-distance-button.rcta-reset")));
            lore.add(MiniText.mm(Strings.text("build.tools.impl.selection.pusher.menu.selection-push-distance-button.lcta-edit")));
        }

        return MenuStack.of(Material.TRIDENT).name(name).lore(lore).build();
    }
}
