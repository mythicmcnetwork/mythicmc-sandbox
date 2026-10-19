package com.mythicmc.sandboxmc.build.history.builtin;

import com.mythicmc.sandboxmc.build.blockvolume.BlockVolume;

public class ReadVolumeChange extends NoChange {
    private final BlockVolume volume;

    public ReadVolumeChange(BlockVolume volume) {
        this.volume = volume;
    }

    public BlockVolume getVolume() {
        return volume;
    }

    @Override
    public long sizeInBytes() {
        return volume.sizeInBytes();
    }
}
