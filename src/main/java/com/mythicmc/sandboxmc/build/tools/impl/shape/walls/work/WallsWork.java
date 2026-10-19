package com.mythicmc.sandboxmc.build.tools.impl.shape.walls.work;

import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.builtin.ApplyVolumeChange;
import com.mythicmc.sandboxmc.build.jobs.work.CuboidWork;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolumeBuilder;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;

public class WallsWork extends CuboidWork {
    private final WallsGenSettings settings;

    private final BlockVolumeBuilder after = new BlockVolumeBuilder();

    public WallsWork(CreativeInstance instance, WallsGenSettings settings) {
        super(instance, settings.boundingBox());
        this.settings = settings;
    }

    @Override
    protected Block compute(Instance instance, Point blockPos, Block existing) {
        if (!isShell(settings.boundingBox(), blockPos, settings.floor(), settings.roof())) {
            return existing;
        }
        if (settings.mask().isIgnored(instance, blockPos, existing)) {
            return existing;
        }
        return settings.pattern().computeBlock(instance, blockPos, patternContext);
    }

    public static boolean isShell(BoundingBox boundingBox, Point blockPos, boolean floor, boolean roof) {
        Vec diff = blockPos.sub(boundingBox.relativeStart()).asVec();
        boolean onWall = diff.x() == 0 || diff.x() == boundingBox.width() - 1
                || diff.z() == 0 || diff.z() == boundingBox.depth() - 1;
        if (onWall) {
            return true;
        }
        if (floor && diff.y() == 0) {
            return true;
        }
        return roof && diff.y() == boundingBox.height() - 1;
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
