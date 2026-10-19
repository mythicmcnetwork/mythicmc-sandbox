package com.mythicmc.sandboxmc.build.jobs.work.cuboid;

import com.mythicmc.sandboxmc.build.blockvolume.BlockVolumeBuilder;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.builtin.ApplyVolumeChange;
import com.mythicmc.sandboxmc.build.jobs.work.CuboidWork;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import org.jetbrains.annotations.Nullable;

public class ReplaceWork extends CuboidWork {
    private final ReplacementConfig replacementConfig;
    private final BlockVolumeBuilder after = new BlockVolumeBuilder();

    public ReplaceWork(Instance instance, BoundingBox cuboid, ReplacementConfig replacementConfig) {
        super(instance, cuboid);
        this.replacementConfig = replacementConfig;
    }

    @Override
    protected Block compute(Instance instance, Point blockPos, Block existing) {
        Block replacement = replacementConfig.computeReplacement(instance, blockPos, existing);
        return replacement;
    }

    @Override
    protected void onChange(Instance instance, Point blockPos, Block before, Block after) {
        this.after.set(blockPos, after);
    }

    @Override
    public Change getChange() {
        return new ApplyVolumeChange(before.build(), after.build());
    }

    @FunctionalInterface
    public interface ReplacementConfig {
        @Nullable
        Block computeReplacement(Instance instance, Point blockPos, Block existing);
    }
}
