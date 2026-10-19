package com.mythicmc.sandboxmc.build.jobs.work;

import com.mythicmc.sandboxmc.bounds.WorldBounds;
import com.mythicmc.sandboxmc.bounds.WorldBoundsService;
import com.mythicmc.sandboxmc.build.blockchange.MultiBlockChange;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolume;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolumeBuilder;
import com.mythicmc.sandboxmc.build.blockvolume.iterator.VolumeIterator;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.builtin.ApplyVolumeChange;
import com.mythicmc.sandboxmc.build.jobs.BlocksWork;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.instance.Instance;

import java.util.function.BooleanSupplier;

public class ApplyBlockVolumeWork implements BlocksWork {
    private final Instance instance;
    private final BlockVolume volume;
    private final VolumeIterator iterator;
    private final BlockVolumeBuilder before = new BlockVolumeBuilder();
    // Cells visited, written or skipped, so progress still advances over cells outside the plot.
    private int visited;

    public ApplyBlockVolumeWork(Instance instance, BlockVolume volume) {
        this.instance = instance;
        this.volume = volume;
        this.iterator = volume.iterator();
    }

    @Override
    public boolean work(BooleanSupplier greenFlag) {
        MultiBlockChange multi = new MultiBlockChange(instance);
        // Undo and redo replay a recorded volume; a cell outside the plot is skipped and not recorded.
        WorldBounds bounds = WorldBoundsService.boundsOf(instance);
        try {
            while (iterator.hasNext()) {
                if (!greenFlag.getAsBoolean()) return false;
                iterator.next((x, y, z, block) -> {
                    visited++;
                    if (bounds != null && !bounds.containsBlock(x, y, z)) {
                        return;
                    }
                    before.set(x, y, z, instance);
                    multi.set(x, y, z, block);
                });
            }
            return true;
        } finally {
            multi.applyAndBroadcast();
        }
    }

    @Override
    public int getPlacedSoFar() {
        return visited;
    }

    @Override
    public int getTotalToPlace() {
        return volume.count();
    }

    @Override
    public BoundingBox getBoundingBox() {
        return volume.toCuboid();
    }

    @Override
    public Change getChange() {
        return new ApplyVolumeChange(before.build(), volume);
    }
}
