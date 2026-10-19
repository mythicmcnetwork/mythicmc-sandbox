package com.mythicmc.sandboxmc.build.masks.lookup;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.selection.TwoCuboidSelection;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.Vec;
import org.jetbrains.annotations.Nullable;

public record MaskWorkCache(
        @Nullable BoundingBox selectionBb,
        Vec lookDir,
        Proximity3dCache proximity3d,
        com.mythicmc.sandboxmc.build.selection.SelectionMask selectionMask
) {
    public MaskWorkCache(BoundingBox selectionBb, Vec lookDir, Proximity3dCache proximity3d) {
        this(selectionBb, lookDir, proximity3d, null);
    }
    public static MaskWorkCache create(BuildPlayer player) {
        BoundingBox selectionBb = null;
        if (player.getSelection() instanceof TwoCuboidSelection two) {
            selectionBb = two.getCuboid();
        }

        Vec lookDir = player.getLookVec();

        return new MaskWorkCache(selectionBb, lookDir, new Proximity3dCache(),
                player.getSelection() instanceof TwoCuboidSelection two ? two.mask() : null);
    }

    public static MaskWorkCache empty() {
        return new MaskWorkCache(null, new Vec(0, 0, 1), new Proximity3dCache());
    }
}
