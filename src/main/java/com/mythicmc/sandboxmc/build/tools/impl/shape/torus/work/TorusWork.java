package com.mythicmc.sandboxmc.build.tools.impl.shape.torus.work;

import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.builtin.ApplyVolumeChange;
import com.mythicmc.sandboxmc.build.jobs.work.CuboidWork;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolumeBuilder;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;

public class TorusWork extends CuboidWork {
    private final TorusGenSettings settings;
    private final BlockVolumeBuilder after = new BlockVolumeBuilder();

    private final double centerX;
    private final double centerY;
    private final double centerZ;
    private final double majorRadius;
    private final double tubeSq;
    private final double innerTubeSq;

    public TorusWork(CreativeInstance instance, TorusGenSettings settings) {
        super(instance, settings.computeBoundingBox());
        this.settings = settings;
        this.centerX = settings.center().blockX();
        this.centerY = settings.center().blockY();
        this.centerZ = settings.center().blockZ();
        this.majorRadius = settings.radius();
        double tube = settings.tube();
        this.tubeSq = tube * tube;
        double inner = Math.max(0, tube - 1);
        this.innerTubeSq = inner * inner;
    }

    @Override
    protected Block compute(Instance instance, Point blockPos, Block existing) {
        double spineDistSq = spineDistSq(blockPos);
        if (spineDistSq > tubeSq) {
            return existing;
        }
        if (settings.hollow() && spineDistSq <= innerTubeSq) {
            return existing; // interior of the tube: only the shell fills
        }
        if (settings.mask().isIgnored(instance, blockPos, existing)) {
            return existing;
        }
        return settings.pattern().computeBlock(instance, blockPos, patternContext);
    }

    /** Squared distance from the tube's circular spine of major radius R in the centre's plane. */
    private double spineDistSq(Point blockPos) {
        double dx = blockPos.blockX() - centerX;
        double dy = blockPos.blockY() - centerY;
        double dz = blockPos.blockZ() - centerZ;
        double planar = Math.sqrt(dx * dx + dz * dz) - majorRadius;
        return planar * planar + dy * dy;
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
