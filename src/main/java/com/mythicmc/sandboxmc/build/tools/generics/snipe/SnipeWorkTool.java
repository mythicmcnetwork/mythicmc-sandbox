package com.mythicmc.sandboxmc.build.tools.generics.snipe;

import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.ChangeMeta;
import com.mythicmc.sandboxmc.build.history.OngoingChange;
import com.mythicmc.sandboxmc.build.history.audit.BuildAudit;
import com.mythicmc.sandboxmc.build.jobs.BlocksJob;
import com.mythicmc.sandboxmc.build.jobs.BlocksWork;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.support.Pitch;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.data.ToolDataDef;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;

/** A tool whose every use queues one {@link BlocksWork} at the sniped block, records it in history and reports when done. */
public abstract class SnipeWorkTool<S, P> extends CreativeTool<S, P> {
    private final String jobTitle;

    protected SnipeWorkTool(CreativeToolType type, ToolDataDef<S, P> dataDef, String jobTitle) {
        super(type, dataDef);
        this.jobTitle = jobTitle;
    }

    public abstract BlocksWork createWork(BuildPlayer player, ToolClick click, BlockVec targetPos, S settings);

    public abstract ChangeMeta createChangeMeta(BuildPlayer player, ToolClick click, S settings);

    public abstract void onJobComplete(BuildPlayer player, ToolClick click, S settings, Change change);

    @Override
    protected final void handleUse(BuildPlayer player, ToolClick click) {
        CreativeInstance instance = player.getInstance();
        BlockVec targetPos = player.getSnipe().computeTarget();

        if (instance.isOutOfBoundsBlock(targetPos)) {
            player.playSound(SoundEvent.BLOCK_NOTE_BLOCK_BIT, Pitch.base(0.5).addRand(0.45));
            player.sendPit(NamedTextColor.RED, Strings.text("build.tools.generics.snipe.snipe-work-handler.out-of-bounds.title"),
                    MiniText.mm(Strings.text("build.tools.generics.snipe.snipe-work-handler.out-of-bounds.body")));
            return;
        }

        ItemStack inHand = player.getItemInMainHand();
        S itemBound = getItemBound(inHand);

        BlocksWork work = createWork(player, click, targetPos, itemBound);
        BlocksJob blocksJob = instance.getJobQueue().trySubmit(jobTitle, getType(), player, work);
        if (blocksJob == null) {
            return;
        }

        ChangeMeta changeMeta = createChangeMeta(player, click, itemBound);
        player.getHistory().add(OngoingChange.fromJob(blocksJob, changeMeta));
        BuildAudit.edit(player, changeMeta);

        blocksJob.future().thenAccept(report -> {
            if (report.cancelled()) return;

            onJobComplete(player, click, itemBound, report.change());

            if (report.hadOutOfBounds()) {
                player.sendPit(NamedTextColor.RED, Strings.text("build.tools.generics.snipe.snipe-work-handler.partial.title"),
                        MiniText.mm(Strings.text("build.tools.generics.snipe.snipe-work-handler.partial.body")));
            }
        });
    }
}
