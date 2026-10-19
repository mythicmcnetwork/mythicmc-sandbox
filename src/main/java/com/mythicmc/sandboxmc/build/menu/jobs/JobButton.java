package com.mythicmc.sandboxmc.build.menu.jobs;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.jobs.BlocksWork;
import com.mythicmc.sandboxmc.build.jobs.BlocksJob;
import com.mythicmc.sandboxmc.build.jobs.BlocksJobQueue;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.support.formatting.BarFmt;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.ArrayList;
import java.util.List;


public class JobButton implements ChestButton {
    private final BlocksJob job;
    private final int slot;

    public JobButton(BlocksJob job, int slot) {
        this.job = job;
        this.slot = slot;
    }

    @Override
    public void clickButton(Player p, ButtonClick click) {
        BuildPlayer player = BuildPlayer.of(p);
        CreativeInstance instance = player.getInstance();

        if (job.isEnded()) {
            player.playSound(SoundEvent.ENTITY_VILLAGER_NO, 0.8);
            Component msg = job.wasCancelled()
                    ? MiniText.mm(Strings.text("build.menu.jobs.job-button.already-cancelled"))
                    : MiniText.mm(Strings.text("build.menu.jobs.job-button.already-completed"));
            player.sendMessage(msg);
            return;
        }

        BlocksJobQueue jobQueue = instance.getJobQueue();
        jobQueue.tryCancelAndNotify(job, player);

        ChestMenuInv.rerenderButton(slot, player.getPlayer());
    }

    @Override
    public ItemStack renderButton(Player player) {
        CreativeToolType toolType = job.getToolType();
        BlocksWork work = job.getWork();

        List<Component> lore = new ArrayList<>();
        lore.add(MiniText.mm(Strings.text("build.menu.jobs.job-button.lore.job-number", "ticket", job.getTicketNumber())));
        lore.add(MiniText.mm(Strings.text("build.menu.jobs.job-button.lore.tool", "tool", job.getToolType().getDisplayName())));
        lore.add(Component.empty());

        String secondsFmt = NumberFmt.ONE_DECIMAL.format(job.getETASeconds()) + "s";
        lore.add(MiniText.mm(Strings.text("build.menu.jobs.job-button.lore.eta", "seconds", secondsFmt)));

        int placed = work.getPlacedSoFar();
        int total = work.getTotalToPlace();
        double percent = total == 0 ? 1.0 : (double) placed / total;
        String barFmt = BarFmt.renderBar(7, percent);
        String percentFmt = NumberFmt.NO_DECIMAL.format(percent * 100) + "%";
        lore.add(MiniText.mm(Strings.text("build.menu.jobs.job-button.lore.progress", "bar", barFmt, "percent", percentFmt)));
        lore.add(MiniText.mm(Strings.text("build.menu.jobs.job-button.lore.blocks", "placed", NumberFmt.NO_DECIMAL.format(placed), "total", NumberFmt.NO_DECIMAL.format(total))));
        lore.add(Component.empty());

        Material icon;
        if (job.isEnded()) {
            icon = Material.GRAY_DYE;
            if (job.wasCancelled()) {
                lore.add(MiniText.mm(Strings.text("build.menu.jobs.job-button.lore.cancelled")));
            } else {
                lore.add(MiniText.mm(Strings.text("build.menu.jobs.job-button.lore.complete")));
            }
        } else {
            icon = toolType.getMaterial();
            lore.add(MiniText.mm(Strings.text("build.menu.jobs.job-button.lore.cta")));
        }

        return MenuStack.of(icon)
                .name(MiniText.mm(Strings.text("build.menu.jobs.job-button.title", "name", job.getName(), "ticket", job.getTicketNumber())))
                .lore(lore)
                .build();
    }
}
