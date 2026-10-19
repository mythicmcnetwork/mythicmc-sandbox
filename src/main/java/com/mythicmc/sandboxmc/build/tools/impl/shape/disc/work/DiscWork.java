package com.mythicmc.sandboxmc.build.tools.impl.shape.disc.work;

import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.builtin.ApplyVolumeChange;
import com.mythicmc.sandboxmc.build.jobs.work.CuboidWork;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolumeBuilder;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;

public class DiscWork extends CuboidWork {
    private final DiscGenSettings settings;
    private final BlockVolumeBuilder after = new BlockVolumeBuilder();

    private final int centerX;
    private final int centerZ;
    private final long radiusSq;
    private final long innerSq;

    public DiscWork(CreativeInstance instance, DiscGenSettings settings) {
        super(instance, settings.computeBoundingBox());
        this.settings = settings;
        this.centerX = settings.center().blockX();
        this.centerZ = settings.center().blockZ();
        long r = settings.radius();
        this.radiusSq = r * r;
        long inner = Math.max(0, r - 1);
        this.innerSq = inner * inner;
    }

    @Override
    protected Block compute(Instance instance, Point blockPos, Block existing) {
        long dx = blockPos.blockX() - centerX;
        long dz = blockPos.blockZ() - centerZ;
        long distSq = dx * dx + dz * dz;

        if (distSq > radiusSq) {
            return existing;
        }
        if (settings.hollow() && distSq <= innerSq) {
            return existing; // interior of a ring
        }
        if (settings.mask().isIgnored(instance, blockPos, existing)) {
            return existing;
        }
        return settings.pattern().computeBlock(instance, blockPos, patternContext);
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
