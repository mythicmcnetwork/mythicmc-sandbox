package com.mythicmc.sandboxmc.build.jobs;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.support.BoundingBoxUtils;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.support.NumberFmt;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import com.mythicmc.sandboxmc.build.ux.messaging.MsgCat;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Point;
import net.minestom.server.event.EventDispatcher;
import net.minestom.server.instance.Instance;
import net.minestom.server.sound.SoundEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public class BlocksJobQueue {
    private static final int BLOCKS_PER_TICK = 2000;
    // A copy or fill holds every block it touches in memory (and again in history), so one job is capped.
    // Undo and redo replay a change that already passed this cap and are exempt.
    public static final long MAX_JOB_VOLUME = 4_000_000;
    private static final AtomicInteger ACTIVE = new AtomicInteger();
    public static int activeJobs() { return ACTIVE.get(); }

    private final Instance instance;
    private final int maxConcurrentJobs;
    private final AtomicInteger ticketNumbers = new AtomicInteger();
    private final List<BlocksJob> jobs = new ArrayList<>();
    // Set by cancelAll when the instance unloads: a late continuation must not queue work nothing ticks.
    private volatile boolean closed;

    public BlocksJobQueue(Instance instance, int maxConcurrentJobs) {
        this.instance = instance;
        this.maxConcurrentJobs = maxConcurrentJobs;
    }

    public Instance getInstance() {
        return instance;
    }

    @Nullable
    public BlocksJob getJob(int ticketNumber) {
        return jobs.stream().filter(job -> job.getTicketNumber() == ticketNumber).findFirst().orElse(null);
    }

    @Nullable
    public BlocksJob getJob(Point point) {
        return jobs.stream().filter(job -> contains(job.getWork().getBoundingBox(), point)).findFirst().orElse(null);
    }

    public List<BlocksJob> getJobs() {
        return jobs;
    }

    @Nullable
    public BlocksJob trySubmit(String name, CreativeToolType toolType, BuildPlayer player, BlocksWork work) {
        long volume = BoundingBoxUtils.volumeRounded(work.getBoundingBox());
        if (toolType != CreativeToolType.HISTORY && volume > MAX_JOB_VOLUME) {
            player.playSound(SoundEvent.ENTITY_ZOMBIE_AMBIENT, 1.4, 0.6);
            player.sendPit(NamedTextColor.RED, Strings.text("build.jobs.blocks-job-queue.too-large.title"),
                    MiniText.mm(Strings.text("build.jobs.blocks-job-queue.too-large.message", "name", name,
                            "volume", NumberFmt.NO_DECIMAL.format(volume), "max", NumberFmt.NO_DECIMAL.format(MAX_JOB_VOLUME))));
            return null;
        }
        if (jobs.size() + 1 > maxConcurrentJobs) {
            player.playSound(SoundEvent.ENTITY_ZOMBIE_AMBIENT, 1.4, 0.6);
            player.sendPit(NamedTextColor.RED, Strings.text("build.jobs.blocks-job-queue.jobs-full.title"),
                    MiniText.mm(Strings.text("build.jobs.blocks-job-queue.jobs-full.message", "name", name)));
            return null;
        }

        BoundingBox boundingBox = work.getBoundingBox();
        List<BlocksJob> colliding = jobs.stream()
                .filter(job -> intersectsBlocks(boundingBox, job.getWork().getBoundingBox()))
                .toList();
        if (!colliding.isEmpty()) {
            player.playSound(SoundEvent.ENTITY_ZOMBIE_AMBIENT, 0.89, 0.6);
            if (colliding.size() == 1) {
                BlocksJob collided = colliding.getFirst();
                player.sendPit(NamedTextColor.RED, Strings.text("build.jobs.blocks-job-queue.collision.title"),
                        MiniText.mm(Strings.text("build.jobs.blocks-job-queue.collision.single", "name", name,
                                "job", collided.getName(), "ticket", collided.getTicketNumber())));
            } else {
                String jobsFmt = colliding.stream()
                        .map(job -> Strings.text("build.jobs.blocks-job-queue.collision.item", "job", job.getName(), "ticket", job.getTicketNumber()))
                        .collect(Collectors.joining("<gray>, "));
                player.sendPit(NamedTextColor.RED, Strings.text("build.jobs.blocks-job-queue.collision.title"),
                        MiniText.mm(Strings.text("build.jobs.blocks-job-queue.collision.multi", "name", name, "jobs", jobsFmt)));
            }
            return null;
        }

        BlocksJob job = trySubmit(name, toolType, JobOwner.fromPlayer(player), work);
        if (job == null) {
            return null;
        }
        EventDispatcher.call(new BlocksJobQueuedEvent(player, job));

        double eta = job.getETASeconds();
        if (eta > 0.2) {
            player.playSound(SoundEvent.ENTITY_ALLAY_ITEM_GIVEN, 1.9, 0.2);
        }
        if (eta > 2.0) {
            player.msg().send(MsgCat.JOBS, NamedTextColor.GREEN, Strings.text("build.jobs.blocks-job-queue.job-started.title"),
                    MiniText.mm(Strings.text("build.jobs.blocks-job-queue.job-started.message", "job", job.getName(), "eta", NumberFmt.NO_DECIMAL.format(eta))));
        }

        return job;
    }

    @Nullable
    public BlocksJob trySubmit(String name, CreativeToolType toolType, JobOwner owner, BlocksWork work) {
        if (closed) return null;
        if (jobs.size() + 1 > maxConcurrentJobs) {
            return null;
        }

        BoundingBox boundingBox = work.getBoundingBox();
        boolean collides = jobs.stream().anyMatch(job -> intersectsBlocks(boundingBox, job.getWork().getBoundingBox()));
        if (collides) {
            return null;
        }

        BlocksJob job = new BlocksJob(name, owner, toolType, ticketNumbers.incrementAndGet(), work);
        jobs.add(job);
        ACTIVE.incrementAndGet();
        job.setLastBlocksPerTick(Math.max(1, computeBlocksPerTick() / jobs.size()));
        return job;
    }

    public void cancel(BlocksJob job) {
        if (jobs.remove(job)) {
            ACTIVE.decrementAndGet();
            job.cancel();
        }
    }

    /** Cancel every job, for an instance about to unload: a job left behind never ticks or leaves ACTIVE. */
    public void cancelAll() {
        closed = true;
        for (BlocksJob job : List.copyOf(jobs)) {
            cancel(job);
        }
    }

    public void tryCancelAndNotify(BlocksJob job, BuildPlayer player) {
        if (!player.canEditWorld(true)) {
            return;
        }

        cancel(job);

        player.msg().send(com.mythicmc.sandboxmc.build.ux.messaging.MsgCat.JOBS,
                net.kyori.adventure.text.format.NamedTextColor.RED, Strings.text("build.jobs.blocks-job-queue.cancelled.title"),
                com.mythicmc.sandboxmc.core.gui.support.MiniText.mm(Strings.text("build.jobs.blocks-job-queue.cancelled.message", "job", job.getName())),
                net.minestom.server.sound.SoundEvent.ENTITY_ALLAY_DEATH, 1.8, 0.6);
    }

    public void tick() {
        if (jobs.isEmpty()) return;

        int blocksPerJob = Math.max(1, computeBlocksPerTick() / jobs.size());
        for (BlocksJob job : List.copyOf(jobs)) {
            job.run(blocksPerJob);
        }

        List<BlocksJob> finished = jobs.stream().filter(BlocksJob::isEnded).toList();
        if (finished.isEmpty()) return;

        // Drop them first, settle second. Settling runs the continuations, and those submit the next job
        // over the very same blocks, so a finished job still in the list reads as a collision with itself.
        jobs.removeAll(finished);
        ACTIVE.addAndGet(-finished.size());
        finished.forEach(BlocksJob::settle);
    }

    private int computeBlocksPerTick() {
        return BLOCKS_PER_TICK;
    }

    private static boolean contains(BoundingBox box, Point point) {
        Point start = box.relativeStart();
        Point end = box.relativeEnd();
        return point.x() >= start.x() && point.x() < end.x()
                && point.y() >= start.y() && point.y() < end.y()
                && point.z() >= start.z() && point.z() < end.z();
    }

    private static boolean intersectsBlocks(BoundingBox a, BoundingBox b) {
        Point aStart = a.relativeStart();
        Point aEnd = a.relativeEnd();
        Point bStart = b.relativeStart();
        Point bEnd = b.relativeEnd();
        return aStart.x() < bEnd.x() && aEnd.x() > bStart.x()
                && aStart.y() < bEnd.y() && aEnd.y() > bStart.y()
                && aStart.z() < bEnd.z() && aEnd.z() > bStart.z()
                && BoundingBoxUtils.volumeRounded(a) > 0
                && BoundingBoxUtils.volumeRounded(b) > 0;
    }
}
