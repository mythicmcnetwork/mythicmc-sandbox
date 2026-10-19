package com.mythicmc.sandboxmc.build.tools.impl.fill.work;

import com.mythicmc.sandboxmc.build.blockchange.MultiBlockChange;
import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.builtin.ApplyVolumeChange;
import com.mythicmc.sandboxmc.build.jobs.BlocksJob;
import com.mythicmc.sandboxmc.build.jobs.BlocksJobQueue;
import com.mythicmc.sandboxmc.build.jobs.BlocksWork;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolumeBuilder;
import com.mythicmc.sandboxmc.build.support.CardinalDirection;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockFace;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Set;
import java.util.function.BooleanSupplier;

public class FloodFillBlock implements BlocksWork {
    private final CreativeInstance instance;
    private final Block mustMatch;
    private final CreativePattern pattern;
    private final MaskLookup mask;

    private final Queue<Point> toCheck = new LinkedList<>();
    private final Set<Point> checked = new HashSet<>();

    private final BlockVolumeBuilder before = new BlockVolumeBuilder();
    private final BlockVolumeBuilder after = new BlockVolumeBuilder();

    public static final int MAX_FILL = 110_592; // 48^3

    public FloodFillBlock(CreativeInstance instance, Point initial, CreativePattern pattern, MaskLookup mask) {
        this.instance = instance;
        this.pattern = pattern;
        this.mask = mask;
        this.mustMatch = instance.getBlock(initial);
        toCheck.add(initial);
        mask.setIgnoreBlockMatch(true);
    }

    @Override
    public boolean work(BooleanSupplier greenFlag) {
        MultiBlockChange multi = new MultiBlockChange(instance);
        try {
            BlocksJobQueue jobQueue = instance.getJobQueue();

            while (!toCheck.isEmpty()) {
                if (!greenFlag.getAsBoolean()) {
                    return false;
                }

                Point blockPos = toCheck.poll();
                // Skip unloaded chunks: reading one throws and would abort the job before it records its change.
                if (instance.getChunkAt(blockPos.x(), blockPos.z()) == null) continue;
                Block block = instance.getBlock(blockPos);
                if (!mustMatch.equals(block)) continue;

                BlocksJob job = jobQueue.getJob(blockPos);
                if (job != null && job.getWork() != this) continue;

                if (instance.isOutOfBoundsBlock(blockPos)) continue;

                for (BlockFace face : CardinalDirection.FACES) {
                    Point relPos = blockPos.relative(face);
                    if (checked.add(relPos)) {
                        toCheck.add(relPos);
                    }
                }

                if (mask.isIgnored(instance, blockPos, block)) {
                    continue;
                }

                before.set(blockPos, block);

                Block computed = pattern.computeBlock(instance, blockPos);
                after.set(blockPos, computed);
                multi.set(blockPos, computed);

                if (checked.size() >= MAX_FILL) {
                    return true;
                }
            }

            return true;
        } finally {
            multi.applyAndBroadcast();
        }
    }

    @Override
    public int getPlacedSoFar() {
        return checked.size();
    }

    @Override
    public int getTotalToPlace() {
        return checked.size() + toCheck.size();
    }

    @Override
    public BoundingBox getBoundingBox() {
        return after.getCuboid();
    }

    @Override
    public Change getChange() {
        return new ApplyVolumeChange(before.build(), after.build());
    }
}
