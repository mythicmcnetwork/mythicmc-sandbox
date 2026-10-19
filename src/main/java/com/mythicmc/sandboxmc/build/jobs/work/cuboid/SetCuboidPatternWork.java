package com.mythicmc.sandboxmc.build.jobs.work.cuboid;

import com.mythicmc.sandboxmc.build.blockvolume.BlockVolumeBuilder;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.builtin.ApplyVolumeChange;
import com.mythicmc.sandboxmc.build.jobs.work.CuboidWork;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;

public class SetCuboidPatternWork extends CuboidWork {
    private final CreativePattern pattern;
    private final MaskLookup mask;
    private final BlockVolumeBuilder after = new BlockVolumeBuilder();

    public SetCuboidPatternWork(Instance instance, BoundingBox cuboid, CreativePattern pattern, MaskLookup mask) {
        super(instance, cuboid);
        this.pattern = pattern;
        this.mask = mask;
    }

    @Override
    protected Block compute(Instance instance, Point blockPos, Block existing) {
        if (mask != null && mask.isIgnored(instance, blockPos, existing)) {
            return null;
        }

        Block block = pattern.computeBlock(instance, blockPos, patternContext);
        after.set(blockPos, block);
        return block;
    }

    @Override
    public Change getChange() {
        return new ApplyVolumeChange(before.build(), after.build());
    }
}
