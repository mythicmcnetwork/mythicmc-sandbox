package com.mythicmc.sandboxmc.build.jobs.work.cuboid;

import com.mythicmc.sandboxmc.build.blockvolume.BlockVolumeBuilder;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.builtin.ApplyVolumeChange;
import com.mythicmc.sandboxmc.build.jobs.work.CuboidWork;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;

public abstract class CuboidVolumeWork extends CuboidWork {
    protected final BlockVolumeBuilder after = new BlockVolumeBuilder();

    public CuboidVolumeWork(Instance instance, BoundingBox cuboid) {
        super(instance, cuboid);
    }

    @Override
    protected final void onChange(Instance instance, Point blockPos, Block before, Block after) {
        this.after.set(blockPos, after);
    }

    @Override
    public Change getChange() {
        return new ApplyVolumeChange(before.build(), after.build());
    }
}
