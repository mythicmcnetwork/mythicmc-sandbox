package com.mythicmc.sandboxmc.build.tools.impl.laser.work;

import com.mythicmc.sandboxmc.build.support.ChunkReads;
import com.mythicmc.sandboxmc.build.blockchange.MultiBlockChange;
import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.builtin.ApplyVolumeChange;
import com.mythicmc.sandboxmc.build.jobs.BlocksWork;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolumeBuilder;
import com.mythicmc.sandboxmc.build.tools.impl.laser.mode.LaserMode;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.Chunk;
import net.minestom.server.instance.block.Block;
import net.minestom.server.utils.block.BlockIterator;

import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;

public class LaserWork implements BlocksWork {
    private final CreativeInstance instance;
    private final LaserGenSettings settings;

    private final int length;
    private final LaserMode mode;
    private final Vec dir;

    private final BlockIterator iterator;
    private int lastDist = 0;
    private boolean outOfBounds;

    private final BlockVolumeBuilder before = new BlockVolumeBuilder();
    private final BlockVolumeBuilder after = new BlockVolumeBuilder();

    public LaserWork(CreativeInstance instance, LaserGenSettings settings) {
        this.instance = instance;
        this.settings = settings;

        Vec start = settings.eyePos();
        Vec end = settings.end();

        this.dir = end.sub(start).normalize();
        this.length = (int) Math.ceil(start.distance(end));

        this.mode = settings.mode().create();

        double offset = Math.min(length - 1, settings.offset());
        start = start.add(dir.mul(offset));

        iterator = new BlockIterator(start, dir, 0, length - offset, true);
    }

    @Override
    public boolean work(BooleanSupplier greenFlag) {
        MultiBlockChange multi = new MultiBlockChange(instance);

        try {
            while (iterator.hasNext()) {
                if (!greenFlag.getAsBoolean()) {
                    return false;
                }

                Point center = iterator.next();
                lastDist = (int) Math.floor(center.distance(settings.eyePos()));

                List<BlockVec> around;
                if (settings.radius() == 0) {
                    around = Collections.singletonList(center.asBlockVec());
                } else {
                    around = mode.getBlocksAround(center, dir, settings.radius());
                }

                for (BlockVec blockPos : around) {
                    // Checked before the chunk lookup, so the beam's radius never reads past the wall.
                    if (instance.isOutOfBoundsBlock(blockPos)) {
                        outOfBounds = true;
                        continue;
                    }
                    Chunk chunk = instance.getChunkAt(blockPos);
                    if (chunk == null || !chunk.isLoaded()) continue;

                    Block existing = ChunkReads.block(instance, blockPos);
                    if (!settings.ignoreBlocks() && !existing.isAir()) {
                        continue;
                    }

                    if (settings.mask().isIgnored(instance, blockPos, existing)) {
                        continue;
                    }

                    before.set(blockPos, existing);

                    Block computed = settings.pattern().computeBlock(instance, blockPos);
                    if (computed != existing) {
                        after.set(blockPos, computed);
                        multi.set(blockPos, computed);
                    }
                }
            }
            return true;
        } finally {
            multi.applyAndBroadcast();
        }
    }

    @Override
    public int getPlacedSoFar() {
        return lastDist;
    }

    @Override
    public int getTotalToPlace() {
        return length;
    }

    @Override
    public BoundingBox getBoundingBox() {
        return new BoundingBox(1, 1, 1, settings.eyePos());
    }

    @Override
    public boolean hadOutOfBounds() {
        return outOfBounds;
    }

    @Override
    public Change getChange() {
        return new ApplyVolumeChange(before.build(), after.build());
    }
}
