package com.mythicmc.sandboxmc.build.blockvolume;

import com.mythicmc.sandboxmc.build.blockvolume.iterator.VolumeIterator;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.instance.block.Block;
import org.jetbrains.annotations.Nullable;

public interface BlockVolume {
    // world coordinates, null if outside bounds
    @Nullable
    Block getBlock(int x, int y, int z);

    VolumeIterator iterator();

    int count();

    BoundingBox toCuboid();

    long sizeInBytes();
}
