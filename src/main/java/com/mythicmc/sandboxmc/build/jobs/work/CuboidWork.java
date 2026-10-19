package com.mythicmc.sandboxmc.build.jobs.work;

import com.mythicmc.sandboxmc.build.support.ChunkReads;
import com.mythicmc.sandboxmc.build.blockchange.MultiBlockChange;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolumeBuilder;
import com.mythicmc.sandboxmc.build.jobs.BlocksWork;
import com.mythicmc.sandboxmc.build.patterns.PatternContext;
import com.mythicmc.sandboxmc.build.support.BoundingBoxUtils;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.world.DimensionType;

import java.util.function.BooleanSupplier;

public abstract class CuboidWork implements BlocksWork {
    protected final Instance instance;
    protected final BoundingBox cuboid;
    protected final BlockVolumeBuilder before = new BlockVolumeBuilder();
    protected final PatternContext patternContext;

    private int dx;
    private int dy;
    private int dz;
    private int iterations;
    private boolean outOfBounds;

    public CuboidWork(Instance instance, BoundingBox cuboid) {
        this.instance = instance;
        this.cuboid = cuboid;
        this.patternContext = PatternContext.of(cuboid);
    }

    @Override
    public final boolean work(BooleanSupplier greenFlag) {
        MultiBlockChange multi = new MultiBlockChange(instance);
        try {
            for (; dy < cuboid.height(); ++dy) {
                for (; dz < cuboid.depth(); ++dz) {
                    for (; dx < cuboid.width(); ++dx) {
                        if (!greenFlag.getAsBoolean()) return false;
                        ++iterations;

                        Point blockPos = cuboid.relativeStart().add(dx, dy, dz);
                        if (isOutOfBounds(blockPos)) {
                            outOfBounds = true;
                            continue;
                        }

                        Block blockBefore = ChunkReads.block(instance, blockPos);
                        Block computed = compute(instance, blockPos, blockBefore);
                        if (computed == null) continue;
                        if (!computed.equals(blockBefore) || computed.hasNbt()) {
                            before.set(blockPos, blockBefore);
                            onChange(instance, blockPos, blockBefore, computed);
                            multi.set(blockPos, computed);
                        }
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

    protected abstract Block compute(Instance instance, Point blockPos, Block existing);

    protected void onChange(Instance instance, Point blockPos, Block before, Block after) {
    }

    @Override
    public final int getPlacedSoFar() {
        return iterations;
    }

    @Override
    public final int getTotalToPlace() {
        return (int) BoundingBoxUtils.volumeRounded(cuboid);
    }

    @Override
    public final BoundingBox getBoundingBox() {
        return cuboid;
    }

    @Override
    public boolean hadOutOfBounds() {
        return outOfBounds;
    }

    protected boolean isOutOfBounds(Point point) {
        // The plot border, not just the vertical dimension limits.
        if (instance instanceof com.mythicmc.sandboxmc.build.CreativeInstance creative && creative.isOutOfBoundsBlock(point)) {
            return true;
        }
        DimensionType dimension = instance.getCachedDimensionType();
        return point.blockY() < dimension.minY() || point.blockY() >= dimension.minY() + dimension.height();
    }
}
