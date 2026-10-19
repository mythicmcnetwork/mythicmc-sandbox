package com.mythicmc.sandboxmc.build.tools.impl.path.work;

import com.mythicmc.sandboxmc.build.support.ChunkReads;
import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.blockchange.MultiBlockChange;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolumeBuilder;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.builtin.ApplyVolumeChange;
import com.mythicmc.sandboxmc.build.jobs.BlocksWork;
import com.mythicmc.sandboxmc.build.patterns.PatternContext;
import com.mythicmc.sandboxmc.build.support.BoundingBoxUtils;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.world.DimensionType;

import java.util.function.BooleanSupplier;

// Walks one segment at a time: a turning path fills a small fraction of its bounding box.
public class PathWork implements BlocksWork {
    private final Instance instance;
    private final PathGen pathGen;
    private final BoundingBox boundingBox;
    private final PatternContext patternContext;
    private final int totalToPlace;

    private final BlockVolumeBuilder before = new BlockVolumeBuilder();
    private final BlockVolumeBuilder after = new BlockVolumeBuilder();

    private int segment;
    private int dx;
    private int dy;
    private int dz;
    private int iterations;
    private boolean outOfBounds;

    public PathWork(CreativeInstance instance, PathGen pathGen) {
        this.instance = instance;
        this.pathGen = pathGen;
        this.boundingBox = pathGen.computeBoundingBox();
        this.patternContext = PatternContext.of(boundingBox);

        int total = 0;
        for (int i = 0; i < pathGen.segmentCount(); ++i) {
            total += (int) BoundingBoxUtils.volumeRounded(pathGen.segmentBox(i));
        }
        this.totalToPlace = total;
    }

    @Override
    public boolean work(BooleanSupplier greenFlag) {
        MultiBlockChange multi = new MultiBlockChange(instance);
        try {
            for (; segment < pathGen.segmentCount(); ++segment) {
                BoundingBox box = pathGen.segmentBox(segment);
                for (; dy < box.height(); ++dy) {
                    for (; dz < box.depth(); ++dz) {
                        for (; dx < box.width(); ++dx) {
                            if (!greenFlag.getAsBoolean()) return false;
                            ++iterations;

                            Point blockPos = box.relativeStart().add(dx, dy, dz);
                            if (isOutOfBounds(blockPos)) {
                                outOfBounds = true;
                                continue;
                            }

                            if (!pathGen.containsInSegment(segment, blockPos)) {
                                continue;
                            }

                            // Segments overlap at turns. The first one to reach a block recorded the true "before" state;
                            // revisiting would overwrite it with this job's own block and break undo.
                            if (visitedByEarlierSegment(blockPos)) {
                                continue;
                            }

                            Block blockBefore = ChunkReads.block(instance, blockPos);
                            Block computed = compute(blockPos, blockBefore);
                            if (!computed.equals(blockBefore) || computed.hasNbt()) {
                                before.set(blockPos, blockBefore);
                                after.set(blockPos, computed);
                                multi.set(blockPos, computed);
                            }
                        }
                        dx = 0;
                    }
                    dz = 0;
                }
                dy = 0;
            }
            return true;
        } finally {
            multi.applyAndBroadcast();
        }
    }

    private boolean visitedByEarlierSegment(Point blockPos) {
        for (int earlier = 0; earlier < segment; ++earlier) {
            if (pathGen.containsInSegment(earlier, blockPos)) {
                return true;
            }
        }
        return false;
    }

    private Block compute(Point blockPos, Block existing) {
        if (pathGen.mask().isIgnored(instance, blockPos, existing)) {
            return existing;
        }
        return pathGen.pattern().computeBlock(instance, blockPos, patternContext);
    }

    @Override
    public int getPlacedSoFar() {
        return iterations;
    }

    @Override
    public int getTotalToPlace() {
        return totalToPlace;
    }

    @Override
    public BoundingBox getBoundingBox() {
        return boundingBox;
    }

    @Override
    public boolean hadOutOfBounds() {
        return outOfBounds;
    }

    @Override
    public Change getChange() {
        return new ApplyVolumeChange(before.build(), after.build());
    }

    private boolean isOutOfBounds(Point point) {
        if (instance instanceof CreativeInstance creative && creative.isOutOfBoundsBlock(point)) {
            return true;
        }
        DimensionType dimension = instance.getCachedDimensionType();
        return point.blockY() < dimension.minY() || point.blockY() >= dimension.minY() + dimension.height();
    }
}
