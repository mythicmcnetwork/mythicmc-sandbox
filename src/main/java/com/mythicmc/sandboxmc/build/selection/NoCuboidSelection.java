package com.mythicmc.sandboxmc.build.selection;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.selection.rendering.DisplayCuboid;
import com.mythicmc.sandboxmc.build.support.SelectionCuboidStorage;
import com.mythicmc.sandboxmc.build.tools.CreativeToolType;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.color.Color;
import net.minestom.server.coordinate.Vec;
import org.jetbrains.annotations.Nullable;

public final class NoCuboidSelection implements CuboidSelection {
    private final BuildPlayer player;

    private DisplayCuboid selectCuboid;

    public NoCuboidSelection(BuildPlayer player) {
        this(player, null);
    }

    public NoCuboidSelection(BuildPlayer player, @Nullable DisplayCuboid selectCuboid) {
        this.player = player;
        this.selectCuboid = selectCuboid;
        if (selectCuboid != null) {
            selectCuboid.withGlowColor(getHighlightColor());
        }
    }

    @Override
    public void tick() {
        if (player.isHoldingTool(CreativeToolType.SELECTION)) {
            tickWithTool();
        } else {
            tickWithoutTool();
        }
    }

    private void tickWithTool() {
        spawnCuboid();

        Vec selectedBlock = player.getSnipe().computeTarget().asVec();
        BoundingBox boundingBox = new BoundingBox(1, 1, 1, selectedBlock.apply(Vec.Operator.FLOOR));
        selectCuboid.withInterpolation(false).adjust(boundingBox);
    }

    private void spawnCuboid() {
        Vec selectedBlock = player.getSnipe().computeTarget().asVec();
        BoundingBox boundingBox = new BoundingBox(1, 1, 1, selectedBlock.apply(Vec.Operator.FLOOR));
        if (selectCuboid == null) {
            Color highlightColor = getHighlightColor();
            selectCuboid = DisplayCuboid.spawn(player.getInstance(), boundingBox, player.getPlayer())
                    .withGlowColor(highlightColor);
        }
    }

    private void tickWithoutTool() {
        if (selectCuboid == null) return;
        selectCuboid.remove();
        selectCuboid = null;
    }

    @Override
    public void remove() {
        if (selectCuboid != null) {
            selectCuboid.remove();
        }
    }

    public OneCuboidSelection selectFirst(Vec point) {
        spawnCuboid();
        return new OneCuboidSelection(player, point, selectCuboid);
    }

    public Color getHighlightColor() {
        return player.getCreativeStorage().getSelectionColors().getNoSelection();
    }

    @Override
    public SelectionCuboidStorage toStorage() {
        return new SelectionCuboidStorage(null, null);
    }
}
