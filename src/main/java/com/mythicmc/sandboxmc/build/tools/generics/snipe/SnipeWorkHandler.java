package com.mythicmc.sandboxmc.build.tools.generics.snipe;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.history.ChangeMeta;
import com.mythicmc.sandboxmc.build.history.OngoingChange;
import com.mythicmc.sandboxmc.build.history.audit.BuildAudit;
import com.mythicmc.sandboxmc.build.jobs.BlocksJob;
import com.mythicmc.sandboxmc.build.jobs.BlocksWork;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;


public class SnipeWorkHandler<ItemBound, Tool extends CreativeTool<ItemBound, ?> & SnipeWorkTool<ItemBound>> {
    private final String jobTitle;
    protected final Tool tool;

    public SnipeWorkHandler(String jobTitle, Tool tool) {
        this.jobTitle = jobTitle;
        this.tool = tool;
    }

    public void handleUse(BuildPlayer player, ToolClick click) {
        CreativeInstance instance = player.getInstance();
        BlockVec targetPos = player.getSnipe().computeTarget();

        if (instance.isOutOfBoundsBlock(targetPos)) {
            player.playSound(SoundEvent.BLOCK_NOTE_BLOCK_BIT, Pitch.base(0.5).addRand(0.45));
            player.sendPit(NamedTextColor.RED, Strings.text("build.tools.generics.snipe.snipe-work-handler.out-of-bounds.title"),
                    MiniText.mm(Strings.text("build.tools.generics.snipe.snipe-work-handler.out-of-bounds.body")));
            return;
        }

        ItemStack inHand = player.getItemInMainHand();
        ItemBound itemBound = tool.getItemBound(inHand);

        BlocksWork work = tool.createWork(player, click, targetPos, itemBound);
        BlocksJob blocksJob = instance.getJobQueue().trySubmit(jobTitle, tool.getType(), player, work);
        if (blocksJob == null) {
            return;
        }

        ChangeMeta changeMeta = tool.createChangeMeta(player, click, itemBound);
        player.getHistory().add(OngoingChange.fromJob(blocksJob, changeMeta));
        BuildAudit.edit(player, changeMeta);

        blocksJob.future().thenAccept(report -> {
            if (report.cancelled()) return;

            tool.onJobComplete(player, click, itemBound, report.change());

            if (report.hadOutOfBounds()) {
                player.sendPit(NamedTextColor.RED, Strings.text("build.tools.generics.snipe.snipe-work-handler.partial.title"),
                        MiniText.mm(Strings.text("build.tools.generics.snipe.snipe-work-handler.partial.body")));
            }
        });
    }
}
