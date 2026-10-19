package com.mythicmc.sandboxmc.build.menu.jobs;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.jobs.CancelJobCommand;
import com.mythicmc.sandboxmc.build.jobs.BlocksJob;
import com.mythicmc.sandboxmc.core.gui.support.InputFmt;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;


public class CancelLatestJobButton implements ChestButton {
    private final int slot;

    public CancelLatestJobButton(int slot) {
        this.slot = slot;
    }

    @Override
    public void clickButton(Player player, ButtonClick click) {
        CancelJobCommand.cancelLatestJob(BuildPlayer.of(player));
        ChestMenuInv.rerenderButton(slot, player);
    }

    @Override
    public ItemStack renderButton(Player p) {
        BuildPlayer player = BuildPlayer.of(p);

        List<Component> lore = new ArrayList<>();
        lore.add(MiniText.mm("<cmd>" + String.valueOf(CancelJobCommand.LABEL)));
        lore.add(Component.empty());

        lore.addAll(MiniText.wrap(Strings.text("build.menu.jobs.cancel-latest-job-button.lore.description")));
        lore.add(Component.empty());

        lore.addAll(MiniText.wrap(Strings.text("build.menu.jobs.cancel-latest-job-button.lore.usage", "keyboard", InputFmt.KEYBOARD, "label", CancelJobCommand.LABEL)));
        lore.add(Component.empty());

        BlocksJob latestJob = CancelJobCommand.getLatestIncompleteJob(player);
        if (latestJob == null) {
            lore.add(MiniText.mm(Strings.text("build.menu.jobs.cancel-latest-job-button.lore.no-job")));
        } else {
            lore.add(MiniText.mm(Strings.text("build.menu.jobs.cancel-latest-job-button.lore.latest-job", "name", latestJob.getName(), "ticket", latestJob.getTicketNumber())));
            lore.add(Component.empty());
            lore.add(MiniText.mm(Strings.text("build.menu.jobs.cancel-latest-job-button.lore.cta")));
        }

        return MenuStack.of(Material.TNT)
                .name(MiniText.mm(Strings.text("build.menu.jobs.cancel-latest-job-button.title")))
                .lore(lore)
                .build();
    }
}
