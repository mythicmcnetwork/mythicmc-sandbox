package com.mythicmc.sandboxmc.build.jobs.work.pasting;

import com.mythicmc.sandboxmc.build.blockvolume.BlockVolume;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.settings.ClipFlip;
import com.mythicmc.sandboxmc.build.tools.impl.copypaste.settings.ClipRotation;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;

public record Pasting(
        BlockVolume volume,
        MaskLookup mask,
        Point start,
        Vec rotationPivot,
        ClipRotation rotation,
        ClipFlip flip,
        boolean ignorePasteAir,
        boolean ignoreMasks,
        boolean transformProperties
) {
}
