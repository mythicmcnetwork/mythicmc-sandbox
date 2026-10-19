package com.mythicmc.sandboxmc.build.jobs.work.cuboid;

import com.mythicmc.sandboxmc.build.blockvolume.BlockVolume;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolumeBuilder;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.builtin.ReadVolumeChange;
import com.mythicmc.sandboxmc.build.jobs.work.CuboidWork;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;

public class ReadVolumeWork extends CuboidWork {
    private final java.util.function.Predicate<Point> included;
    private final BlockVolumeBuilder builder = new BlockVolumeBuilder();

    public ReadVolumeWork(Instance instance, BoundingBox cuboid) {
        this(instance, cuboid, point -> true);
    }

    public ReadVolumeWork(Instance instance, BoundingBox cuboid, java.util.function.Predicate<Point> included) {
        super(instance, cuboid);
        this.included = included;
    }

    @Override
    protected Block compute(Instance instance, Point blockPos, Block existing) {
        if (included.test(blockPos)) builder.set(blockPos, existing);
        return null; // Read-only, including blocks with NBT.
    }

    @Override
    public Change getChange() {
        BlockVolume volume = builder.build();
        return new ReadVolumeChange(volume);
    }
}
