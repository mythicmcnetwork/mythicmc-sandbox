package com.mythicmc.sandboxmc.build.commands.jobs;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.commands.CreativeExecutor;
import com.mythicmc.sandboxmc.build.jobs.BlocksJob;
import com.mythicmc.sandboxmc.build.jobs.BlocksJobQueue;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.CommandContext;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentInteger;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;


public class CancelJobCommand extends Command {
    public static final String LABEL = "cancel";

    public CancelJobCommand() {
        super(LABEL);

        setDefaultExecutor(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                cancelLatestJob(player);
            }
        });

        ArgumentInteger jobNumberArg = ArgumentType.Integer("job number");
        addSyntax(new CreativeExecutor() {
            @Override
            public void apply(@NotNull BuildPlayer player, @NotNull CommandContext context) {
                int jobNumber = context.get(jobNumberArg);
                cancelJob(player, jobNumber);
            }
        }, jobNumberArg);
    }

    public static void cancelJob(BuildPlayer player, int jobNumber) {
        BlocksJobQueue jobQueue = player.getInstance().getJobQueue();
        BlocksJob job = jobQueue.getJob(jobNumber);
        if (job == null || job.isEnded()) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.commands.jobs.cancel-job-command.not-found.title"), MiniText.mm(Strings.text("build.commands.jobs.cancel-job-command.not-found.message")));
            return;
        }

        jobQueue.tryCancelAndNotify(job, player);
    }

    @Nullable
    public static BlocksJob getLatestIncompleteJob(BuildPlayer player) {
        BlocksJobQueue jobQueue = player.getInstance().getJobQueue();
        List<BlocksJob> jobs = jobQueue.getJobs();
        return jobs.stream()
                .filter(job -> job.getOwner().is(player) && !job.isEnded())
                .max(Comparator.comparingLong(BlocksJob::getTicketNumber))
                .orElse(null);
    }

    public static void cancelLatestJob(BuildPlayer player) {
        BlocksJob latestJob = getLatestIncompleteJob(player);

        if (latestJob == null) {
            player.playSound(SoundEvent.ENTITY_ZOMBIE_HORSE_HURT, 0.8, 0.7);
            player.sendPit(NamedTextColor.RED, Strings.text("build.commands.jobs.cancel-job-command.no-jobs.title"), MiniText.mm(Strings.text("build.commands.jobs.cancel-job-command.no-jobs.message")));
            return;
        }

        BlocksJobQueue jobQueue = player.getInstance().getJobQueue();
        jobQueue.tryCancelAndNotify(latestJob, player);
    }
}
