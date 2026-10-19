package com.mythicmc.sandboxmc.build.blockvolume.iterator;

public interface VolumeIterator {
    boolean hasNext();

    void next(BlockConsumer consumer);
}
