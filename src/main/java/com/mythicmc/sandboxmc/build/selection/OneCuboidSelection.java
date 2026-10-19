package com.mythicmc.sandboxmc.build.selection;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.selection.rendering.DisplayCuboid;
import com.mythicmc.sandboxmc.build.support.SelectionCuboidStorage;
import com.mythicmc.sandboxmc.build.support.StorageVec;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.color.Color;
import net.minestom.server.coordinate.Vec;

public final class OneCuboidSelection implements CuboidSelection {
    private final BuildPlayer player;
    private final Vec pos1;

    private final DisplayCuboid selectCuboid;

    public OneCuboidSelection(BuildPlayer player, Vec pos1, DisplayCuboid selectCuboid) {
        this.player = player;
        this.pos1 = pos1;
        this.selectCuboid = selectCuboid;
        selectCuboid.withGlowColor(player.getCreativeStorage().getSelectionColors().getOneSelection());
    }

    public Vec getPos1() {
        return pos1;
    }

    @Override
    public void tick() {
        if (player.isHoldingTool(CreativeToolType.SELECTION)) {
            BoundingBox boundingBox = getHoverBoundingBox(player, pos1);
            selectCuboid.withInterpolation(true).adjust(boundingBox);
        }
    }

    public OneCuboidSelection selectFirst(Vec pos1) {
        return new OneCuboidSelection(player, pos1, selectCuboid);
    }

    public TwoCuboidSelection selectSecond(Vec pos2) {
        return new TwoCuboidSelection(player, pos1, pos2, selectCuboid);
    }

    @Override
    public void remove() {
        if (selectCuboid != null) {
            selectCuboid.remove();
        }
    }

    public Color getHighlightColor() {
        return player.getCreativeStorage().getSelectionColors().getOneSelection();
    }

    @Override
    public SelectionCuboidStorage toStorage() {
        return new SelectionCuboidStorage(new StorageVec(pos1), null);
    }

    public static BoundingBox getHoverBoundingBox(BuildPlayer player, Vec pos1) {
        Vec pos2 = player.getSnipe().computeTarget().asVec();

        Vec corner1 = pos1.min(pos2);
        Vec corner2 = pos1.max(pos2).add(1, 1, 1);
        Vec dimensions = corner2.sub(corner1);

        return new BoundingBox(dimensions.x(), dimensions.y(), dimensions.z(), corner1);
    }

    public static OneCuboidSelection spawn(BuildPlayer player, Vec pos1) {
        BoundingBox boundingBox = getHoverBoundingBox(player, pos1);
        DisplayCuboid cuboid = DisplayCuboid.spawn(player.getInstance(), boundingBox, player.getPlayer());
        return new OneCuboidSelection(player, pos1, cuboid);
    }
}
