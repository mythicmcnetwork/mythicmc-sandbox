package com.mythicmc.sandboxmc.build.menu.history.records;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.support.WordUtilsK;
import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.ComponentWrapper;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.history.UndoCommand;
import com.mythicmc.sandboxmc.build.history.ChangeMeta;
import com.mythicmc.sandboxmc.build.history.ChangeRecord;
import com.mythicmc.sandboxmc.build.support.TimeFmt;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;

import java.util.ArrayList;
import java.util.List;


public class PastRecordButtonWithUndo implements ChestButton {
    private final ChangeRecord record;
    private final int index;

    public PastRecordButtonWithUndo(ChangeRecord record, int index) {
        this.record = record;
        this.index = index;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);
        if (index == 0) {
            UndoCommand.undo(player);
            ChestMenuInv.rerender(player.getPlayer());
        }
    }

    @Override
    public ItemStack renderButton(Player player) {
        ChangeMeta meta = record.meta();

        Component name = MiniText.mm(String.valueOf(meta.changeTitleMM()));

        List<Component> lore = new ArrayList<>();
        lore.add(MiniText.mm(Strings.text("build.menu.history.records.past-record-button-with-undo.lore.position", "ordinal", WordUtilsK.ordinal(index + 1))));
        lore.add(Component.empty());

        lore.addAll(ComponentWrapper.wrap(meta.chatText(), 28));
        lore.add(Component.empty());

        lore.add(MiniText.mm(Strings.text("build.menu.history.records.past-record-button-with-undo.lore.tool", "tool", meta.tool().getDisplayName())));

        lore.add(MiniText.mm(Strings.text("build.menu.history.records.past-record-button-with-undo.lore.happened", "time", TimeFmt.naturalTime(record.startTimestamp()))));

        if (index == 0) {
            lore.add(Component.empty());
            lore.add(MiniText.mm(Strings.text("build.menu.history.records.past-record-button-with-undo.lore.cta")));
        }

        return MenuStack.of(meta.tool().getMaterial()).name(name).lore(lore).build();
    }
}
