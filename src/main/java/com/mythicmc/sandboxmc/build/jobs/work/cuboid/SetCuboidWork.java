package com.mythicmc.sandboxmc.build.jobs.work.cuboid;

import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.builtin.SetCuboidChange;
import com.mythicmc.sandboxmc.build.jobs.work.CuboidWork;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;

public class SetCuboidWork extends CuboidWork {
    private final Block fillBlock;

    public SetCuboidWork(Instance instance, BoundingBox cuboid, Block fillBlock) {
        super(instance, cuboid);
        this.fillBlock = fillBlock;
    }

    @Override
    protected Block compute(Instance instance, Point blockPos, Block existing) {
        return fillBlock;
    }

    @Override
    public Change getChange() {
        return new SetCuboidChange(before.build(), fillBlock);
    }
}
