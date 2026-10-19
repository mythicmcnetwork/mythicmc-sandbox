package com.mythicmc.sandboxmc.build.tools.impl.shape.cube.snipe;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.selection.rendering.DisplayCuboid;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cube.CubeTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cube.CubeToolSettings;
import com.mythicmc.sandboxmc.build.tools.snipe.ToolSnipe;
import com.mythicmc.sandboxmc.build.tools.snipe.quick.TargetBlockDisplay;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.SnipeVisibility;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.color.Color;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;

public class CubeSnipe extends ToolSnipe<CubeToolSettings> {
    private final CubeTool tool;

    private TargetBlockDisplay targetDisplay;

    private DisplayCuboid cubeDisplay;

    public CubeSnipe(BuildPlayer player, CubeTool tool) {
        super(player);
        this.tool = tool;
    }

    @Override
    protected void handleTick(BlockVec target, CubeToolSettings settings) {
        SnipeVisibility vis = player.getSnipe().getVisibility();

        if (targetDisplay == null) {
            targetDisplay = new TargetBlockDisplay(this)
                    .withMaterial(vis.editMat(Material.BROWN_STAINED_GLASS))
                    .withGlowColor(vis.editGlow(new Color(255, 170, 0)));
            targetDisplay.setInstance(instance);
        }

        if (!vis.isVisible() && cubeDisplay != null) {
            cubeDisplay.remove();
            cubeDisplay = null;
        }

        if (vis.isVisible()) {
            Vec dimensions = new Vec(
                    settings.getWidth(),
                    settings.getHeight(),
                    settings.getDepth());
            Vec offset = dimensions.mul(0.5).apply(Vec.Operator.FLOOR);
            Vec bbStart = target.asVec().sub(offset);

            BoundingBox boundingBox = new BoundingBox(dimensions.x(), dimensions.y(), dimensions.z(), bbStart);
            if (cubeDisplay == null) {
                cubeDisplay = DisplayCuboid.spawn(instance, boundingBox, getOwner());
            }
            cubeDisplay
                    .withMaterial(vis.editMat(Block.ORANGE_STAINED_GLASS))
                    .withGlowColor(vis.editGlow(new Color(247, 192, 84)))
                    .adjust(boundingBox);
        }
    }

    @Override
    protected void handleRemove() {
        if (targetDisplay != null) {
            targetDisplay.remove();
        }

        if (cubeDisplay != null) {
            cubeDisplay.remove();
        }
    }
}
