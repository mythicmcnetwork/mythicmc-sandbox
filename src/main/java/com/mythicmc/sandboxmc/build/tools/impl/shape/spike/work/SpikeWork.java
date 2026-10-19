package com.mythicmc.sandboxmc.build.tools.impl.shape.spike.work;

import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolumeBuilder;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.builtin.ApplyVolumeChange;
import com.mythicmc.sandboxmc.build.jobs.work.CuboidWork;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;

import java.util.Arrays;
import java.util.List;

/** Cone along an axis: radius at height h is {@code radius * (1 - h/height)^exp}. */
public class SpikeWork extends CuboidWork {
    private final SpikeGenSettings settings;
    private final BlockVolumeBuilder after = new BlockVolumeBuilder();

    private final Vec base;
    private final Vec axis;
    private final double radius;
    private final double height;
    private final double taperExp;

    private static final List<Vec> SHELL_OFFSETS = Arrays.asList(
            new Vec(1, 0, 0), new Vec(-1, 0, 0),
            new Vec(0, 1, 0), new Vec(0, -1, 0),
            new Vec(0, 0, 1), new Vec(0, 0, -1));

    public SpikeWork(CreativeInstance instance, SpikeGenSettings settings) {
        super(instance, settings.computeBoundingBox());
        this.settings = settings;

        this.base = settings.base();
        Vec dir = settings.direction();
        this.axis = dir.lengthSquared() < 1e-6 ? new Vec(0, 1, 0) : dir.normalize();
        this.radius = settings.effectiveRadius();
        this.height = settings.height();
        this.taperExp = 1.0 / Math.max(0.1, settings.chunkiness());
    }

    @Override
    protected Block compute(Instance instance, Point blockPos, Block existing) {
        if (!isInSpike(blockPos)) {
            return existing;
        }
        if (settings.hollow() && !isShell(blockPos)) {
            return existing;
        }
        if (settings.mask().isIgnored(instance, blockPos, existing)) {
            return existing;
        }
        return settings.pattern().computeBlock(instance, blockPos, patternContext);
    }

    private boolean isInSpike(Point blockPos) {
        Vec rel = blockPos.asVec().add(0.5, 0.5, 0.5).sub(base);
        double h = rel.dot(axis);
        if (h < 0 || h > height) {
            return false;
        }
        double t = height <= 0 ? 0.0 : h / height;
        double r = radius * Math.pow(Math.max(0.0, 1.0 - t), taperExp);
        Vec perpendicular = rel.sub(axis.mul(h));
        return perpendicular.lengthSquared() <= r * r;
    }

    private boolean isShell(Point blockPos) {
        for (Vec offset : SHELL_OFFSETS) {
            if (!isInSpike(blockPos.add(offset))) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void onChange(Instance instance, Point blockPos, Block before, Block after) {
        this.after.set(blockPos, after);
    }

    @Override
    public Change getChange() {
        return new ApplyVolumeChange(before.build(), after.build());
    }
}
