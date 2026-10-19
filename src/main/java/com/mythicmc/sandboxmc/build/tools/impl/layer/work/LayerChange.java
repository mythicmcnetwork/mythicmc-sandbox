package com.mythicmc.sandboxmc.build.tools.impl.layer.work;

import com.mythicmc.sandboxmc.build.history.builtin.ApplyVolumeChange;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolume;
import com.mythicmc.sandboxmc.build.support.Axis;

public class LayerChange extends ApplyVolumeChange {
    private final Axis axis;

    public LayerChange(BlockVolume before, BlockVolume after, Axis axis) {
        super(before, after);
        this.axis = axis;
    }

    public Axis getAxis() {
        return axis;
    }
}
