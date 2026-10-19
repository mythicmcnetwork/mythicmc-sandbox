package com.mythicmc.sandboxmc.build.jobs.work.cuboid;

import com.mythicmc.sandboxmc.build.support.ChunkReads;
import com.mythicmc.sandboxmc.build.blockchange.MultiBlockChange;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolume;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolumeBuilder;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.builtin.ApplyVolumeChange;
import com.mythicmc.sandboxmc.build.jobs.BlocksWork;
import com.mythicmc.sandboxmc.build.support.BoundingBoxUtils;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.world.DimensionType;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

public abstract class SnapshottedWork implements BlocksWork {
    private final Instance instance;
    protected final BoundingBox cuboid;
    private int snapshotIndex;
    private int dx;
    private int dy;
    private int dz;
    private int blockIterations;
    private boolean outOfBounds;
    private final BlockVolumeBuilder before = new BlockVolumeBuilder();
    private final List<Snapshot> snapshots = new ArrayList<>();

    public SnapshottedWork(Instance instance, BoundingBox cuboid, int snapshots) {
        this.instance = instance;
        this.cuboid = cuboid;
        for (int i = 0; i < snapshots; ++i) {
            this.snapshots.add(new Snapshot(i, new BlockVolumeBuilder()));
        }
    }

    @Override
    public final boolean work(BooleanSupplier greenFlag) {
        for (; snapshotIndex < snapshots.size(); ++snapshotIndex) {
            Snapshot snapshot = snapshots.get(snapshotIndex);
            Block.Getter getter = snapshotIndex == 0 ? ChunkReads.getter(instance) : snapshots.get(snapshotIndex - 1).after().getter(instance);
            for (; dy < cuboid.height(); ++dy) {
                for (; dz < cuboid.depth(); ++dz) {
                    for (; dx < cuboid.width(); ++dx) {
                        if (!greenFlag.getAsBoolean()) return false;
                        ++blockIterations;

                        Point blockPos = cuboid.relativeStart().add(dx, dy, dz);
                        if (isOutOfBounds(blockPos)) {
                            outOfBounds = true;
                            continue;
                        }

                        Block blockBefore = ChunkReads.block(instance, blockPos);
                        if (snapshotIndex == 0) {
                            before.set(blockPos, blockBefore);
                        }

                        Block computed = computeSnapshot(getter, blockPos, snapshotIndex);
                        snapshot.after().set(blockPos, computed);
                    }
                    dx = 0;
                }
                dz = 0;
            }
            dy = 0;
        }

        MultiBlockChange multi = new MultiBlockChange(instance);
        try {
            BlockVolumeBuilder last = snapshots.getLast().after();
            for (; dy < cuboid.height(); ++dy) {
                for (; dz < cuboid.depth(); ++dz) {
                    for (; dx < cuboid.width(); ++dx) {
                        if (!greenFlag.getAsBoolean()) return false;
                        ++blockIterations;

                        Point blockPos = cuboid.relativeStart().add(dx, dy, dz);
                        if (isOutOfBounds(blockPos)) {
                            outOfBounds = true;
                            continue;
                        }

                        Block block = last.get(blockPos);
                        multi.set(blockPos, block);
                    }
                    dx = 0;
                }
                dz = 0;
            }
            return true;
        } finally {
            multi.applyAndBroadcast();
        }
    }

    protected abstract Block computeSnapshot(Block.Getter before, Point blockPos, int snapshotIndex);

    @Override
    public int getPlacedSoFar() {
        return blockIterations;
    }

    @Override
    public int getTotalToPlace() {
        int volume = (int) BoundingBoxUtils.volumeRounded(cuboid);
        return volume * (snapshots.size() + 1);
    }

    @Override
    public BoundingBox getBoundingBox() {
        return cuboid;
    }

    @Override
    public Change getChange() {
        BlockVolume beforeVol = before.build();
        BlockVolume afterVol = snapshots.getLast().after().build();
        return new ApplyVolumeChange(beforeVol, afterVol);
    }

    @Override
    public boolean hadOutOfBounds() {
        return outOfBounds;
    }

    private boolean isOutOfBounds(Point point) {
        // The plot border, not just the vertical dimension limits.
        if (instance instanceof com.mythicmc.sandboxmc.build.CreativeInstance creative && creative.isOutOfBoundsBlock(point)) {
            return true;
        }
        DimensionType dimension = instance.getCachedDimensionType();
        return point.blockY() < dimension.minY() || point.blockY() >= dimension.minY() + dimension.height();
    }

    private record Snapshot(int index, BlockVolumeBuilder after) {}
}
