package com.mythicmc.sandboxmc.build.tools.impl.move;

import com.mythicmc.sandboxmc.build.blockvolume.BlockVolume;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolumeBuilder;
import com.mythicmc.sandboxmc.build.history.Change;
import com.mythicmc.sandboxmc.build.history.builtin.ApplyVolumeChange;
import com.mythicmc.sandboxmc.build.jobs.work.CuboidWork;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import java.util.ArrayList;
import java.util.List;

/** A single job reserves source and destination, preserving sparse holes and overlap. */
public final class MaskedMoveWork extends CuboidWork {
    private record Entry(Vec source, Vec destination, Block block) {}
    private final BlockVolume planned;
    private final BlockVolumeBuilder after = new BlockVolumeBuilder();
    public MaskedMoveWork(Instance world, BlockVolume volume, Vec delta, MaskLookup mask,
                          boolean ignoreAir, boolean ignoreMasks, boolean cut) {
        super(world, BoundingBox.fromPoints(volume.toCuboid().relativeStart().min(volume.toCuboid().relativeStart().add(delta)),
                volume.toCuboid().relativeEnd().max(volume.toCuboid().relativeEnd().add(delta))));
        List<Entry> entries = new ArrayList<>();
        var iterator = volume.iterator();
        while (iterator.hasNext()) iterator.next((x,y,z,block) -> {
            Vec source = new Vec(x,y,z), destination = source.add(delta);
            if (ignoreAir && block.isAir()) return;
            if (isOutOfBounds(destination)) return;
            if (!ignoreMasks && mask != null && mask.isIgnored(world,destination,world.getBlock(destination))) return;
            entries.add(new Entry(source,destination,block));
        });
        BlockVolumeBuilder plan = new BlockVolumeBuilder();
        if (cut) for (Entry entry : entries) plan.set(entry.source,Block.AIR);
        for (Entry entry : entries) plan.set(entry.destination,entry.block);
        planned = plan.build();
    }
    @Override protected Block compute(Instance world, Point pos, Block existing) {
        return planned.getBlock(pos.blockX(),pos.blockY(),pos.blockZ());
    }
    @Override protected void onChange(Instance world, Point pos, Block existing, Block replacement) {
        after.set(pos,replacement);
    }
    @Override public Change getChange() { return new ApplyVolumeChange(before.build(),after.build()); }
}
