package com.mythicmc.sandboxmc.build.menu.history.records;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.ComponentWrapper;
import com.mythicmc.sandboxmc.build.history.ChangeMeta;
import com.mythicmc.sandboxmc.build.history.OngoingChange;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;

import java.util.ArrayList;
import java.util.List;


public class OngoingButton implements ChestButton {
    private final OngoingChange ongoing;

    public OngoingButton(OngoingChange ongoing) {
        this.ongoing = ongoing;
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {

    }

    @Override
    public ItemStack renderButton(Player player) {
        ChangeMeta meta = ongoing.meta();

        Component name = MiniText.mm(String.valueOf(meta.changeTitleMM()));

        List<Component> lore = new ArrayList<>();
        lore.add(MiniText.mm(Strings.text("build.menu.history.records.ongoing-button.lore.status")));
        lore.add(Component.empty());

        lore.addAll(ComponentWrapper.wrap(meta.chatText(), 28));
        lore.add(Component.empty());

        lore.add(MiniText.mm(Strings.text("build.menu.history.records.ongoing-button.lore.tool", "tool", meta.tool().getDisplayName())));

        return MenuStack.of(meta.tool().getMaterial()).name(name).lore(lore).build();
    }
}
