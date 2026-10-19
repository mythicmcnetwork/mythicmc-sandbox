package com.mythicmc.sandboxmc.region;

import com.mythicmc.sandboxmc.build.commands.patterns.ArgumentPattern;
import com.mythicmc.sandboxmc.build.commands.patterns.PatternParseException;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.PatternContext;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.worldedit.WorldEdit;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.timer.TaskSchedule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Locale;

/**
 * Refills a region with a build pattern for reset_region (a mine reset). Jobs queue FIFO and share one budget of
 * {@link #BLOCKS_PER_TICK} cells a tick, so a big mine never stalls the tick or eats the house's engine time. Each job
 * fills top-down and, on its first slice, lifts everyone inside onto the region's top. Writes go through
 * {@link WorldEdit#writeClamped}, so they stay inside the plot and resend whole chunks.
 */
public final class RegionReset {

    private static final Logger LOGGER = LoggerFactory.getLogger(RegionReset.class);

    /** Same ceiling as a blueprint paste. */
    static final long MAX_VOLUME = 250_000;
    static final int BLOCKS_PER_TICK = 20_000;
    /** Per sandbox, so one house cannot crowd the shared queue. */
    static final int MAX_QUEUED = 8;

    private record Key(Instance instance, String region, int fromY, int toY) {
    }

    private static final ArrayDeque<Job> QUEUE = new ArrayDeque<>();
    private static boolean started;

    private RegionReset() {
    }

    static void start(House house, Region region, String patternText, int fromY, int toY) {
        Instance instance = house.instance();
        if (instance == null) {
            throw new IllegalStateException("reset_region '" + region.name + "': the sandbox is not loaded");
        }
        List<RegionBox> boxes = List.copyOf(region.boxes);
        if (boxes.isEmpty()) {
            throw new IllegalArgumentException("reset_region '" + region.name + "': the region has no boxes");
        }
        int lo = Math.min(fromY, toY), hi = Math.max(fromY, toY);
        long volume = 0;
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (RegionBox b : boxes) {
            int rows = Math.min(hi, b.maxY()) - Math.max(lo, b.minY()) + 1;
            if (rows > 0) {
                volume += (long) rows * (b.maxX() - b.minX() + 1) * (b.maxZ() - b.minZ() + 1);
            }
            minX = Math.min(minX, b.minX());
            minY = Math.min(minY, b.minY());
            minZ = Math.min(minZ, b.minZ());
            maxX = Math.max(maxX, b.maxX());
            maxY = Math.max(maxY, b.maxY());
            maxZ = Math.max(maxZ, b.maxZ());
        }
        if (volume > MAX_VOLUME) {
            throw new IllegalArgumentException("reset_region '" + region.name + "': " + volume
                    + " blocks between Y " + lo + " and " + hi + ", max " + MAX_VOLUME);
        }
        CreativePattern pattern;
        try {
            pattern = ArgumentPattern.parsePattern(patternText);
        } catch (PatternParseException e) {
            throw new IllegalArgumentException("reset_region '" + region.name + "': bad pattern '" + patternText
                    + "': " + e.getMessage(), e);
        }
        PatternContext context = new PatternContext(new Vec(minX, minY, minZ), new Vec(maxX, maxY, maxZ));
        Key key = new Key(instance, region.name.toLowerCase(Locale.ROOT), lo, hi);
        synchronized (QUEUE) {
            int mine = 0;
            for (Job queued : QUEUE) {
                if (queued.key.equals(key)) {
                    return; // this exact reset is already running
                }
                if (queued.key.instance == instance) {
                    mine++;
                }
            }
            if (mine >= MAX_QUEUED) {
                throw new IllegalStateException("reset_region '" + region.name + "': " + MAX_QUEUED
                        + " resets already queued in this sandbox");
            }
            QUEUE.add(new Job(key, boxes, pattern, context, lo, hi, maxY + 1));
            if (!started) {
                started = true;
                MinecraftServer.getSchedulerManager().scheduleTask(RegionReset::tick,
                        TaskSchedule.tick(1), TaskSchedule.tick(1));
            }
        }
    }

    private static void tick() {
        int budget = BLOCKS_PER_TICK;
        while (budget > 0) {
            Job job;
            synchronized (QUEUE) {
                job = QUEUE.peek();
            }
            if (job == null) {
                return;
            }
            boolean failed = false;
            if (job.key.instance.isRegistered()) {
                try {
                    budget -= job.run(budget);
                } catch (RuntimeException e) {
                    // Dropped, or it would throw again every tick at the head of the queue.
                    LOGGER.error("reset_region '{}' failed and was dropped", job.key.region, e);
                    failed = true;
                }
            }
            if (failed || job.done() || !job.key.instance.isRegistered()) {
                synchronized (QUEUE) {
                    QUEUE.remove(job);
                }
            }
        }
    }

    private static final class Job {
        final Key key;
        final List<RegionBox> boxes;
        final CreativePattern pattern;
        final PatternContext context;
        final int fromY, toY, liftY;
        boolean lifted, begun;
        int box, x, y, z;

        Job(Key key, List<RegionBox> boxes, CreativePattern pattern, PatternContext context,
            int fromY, int toY, int liftY) {
            this.key = key;
            this.boxes = boxes;
            this.pattern = pattern;
            this.context = context;
            this.fromY = fromY;
            this.toY = toY;
            this.liftY = liftY;
        }

        boolean done() {
            return box >= boxes.size();
        }

        /** Visits up to {@code budget} cells, top row first; returns how many it visited. */
        int run(int budget) {
            Instance instance = key.instance;
            int visited = 0;
            while (visited < budget && box < boxes.size()) {
                RegionBox b = boxes.get(box);
                if (!begun) {
                    y = Math.min(toY, b.maxY());
                    x = b.minX();
                    z = b.minZ();
                    begun = true;
                }
                if (y < Math.max(fromY, b.minY())) {
                    box++;
                    begun = false;
                    continue;
                }
                Vec cell = new Vec(x + 0.5, y + 0.5, z + 0.5);
                if (b.contains(cell)) {
                    Block next = pattern.computeBlock(instance, cell, context);
                    // Tile entities are skipped, as in a paste: a wall of them lags the server.
                    if (next != null && !next.registry().isBlockEntity()) {
                        WorldEdit.writeClamped(instance, x, y, z, next);
                    }
                }
                visited++;
                if (++z > b.maxZ()) {
                    z = b.minZ();
                    if (++x > b.maxX()) {
                        x = b.minX();
                        y--;
                    }
                }
            }
            if (!lifted) {
                lifted = true;
                lift(instance);
            }
            return visited;
        }

        /** After the first slice, so the top rows exist under the players' feet. */
        private void lift(Instance instance) {
            for (Player player : instance.getPlayers()) {
                Point at = player.getPosition();
                for (RegionBox b : boxes) {
                    if (b.contains(at)) {
                        player.teleport(player.getPosition().withY(liftY));
                        break;
                    }
                }
            }
        }
    }
}
