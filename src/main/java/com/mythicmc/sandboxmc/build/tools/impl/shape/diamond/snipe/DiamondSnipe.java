package com.mythicmc.sandboxmc.build.tools.impl.shape.diamond.snipe;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.selection.rendering.DisplayCuboid;
import com.mythicmc.sandboxmc.build.tools.impl.shape.diamond.DiamondTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.diamond.DiamondToolSettings;
import com.mythicmc.sandboxmc.build.tools.snipe.ToolSnipe;
import com.mythicmc.sandboxmc.build.tools.snipe.quick.TargetBlockDisplay;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.SnipeVisibility;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.color.Color;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;

public class DiamondSnipe extends ToolSnipe<DiamondToolSettings> {
    private final DiamondTool tool;

    private TargetBlockDisplay targetDisplay;
    private DisplayCuboid boxDisplay;

    public DiamondSnipe(BuildPlayer player, DiamondTool tool) {
        super(player);
        this.tool = tool;
    }

    @Override
    protected void handleTick(BlockVec target, DiamondToolSettings settings) {
        SnipeVisibility vis = player.getSnipe().getVisibility();

        if (targetDisplay == null) {
            targetDisplay = new TargetBlockDisplay(this)
                    .withMaterial(vis.editMat(Material.LIGHT_BLUE_STAINED_GLASS))
                    .withGlowColor(vis.editGlow(new Color(100, 180, 255)));
            targetDisplay.setInstance(instance);
        }

        if (!vis.isVisible() && boxDisplay != null) {
            boxDisplay.remove();
            boxDisplay = null;
        }

        if (vis.isVisible()) {
            int radius = (int) settings.getRadius();
            int side = radius * 2 + 1;
            Vec bbStart = target.asVec().sub(radius, radius, radius);
            BoundingBox boundingBox = new BoundingBox(side, side, side, bbStart);
            if (boxDisplay == null) {
                boxDisplay = DisplayCuboid.spawn(instance, boundingBox, getOwner());
            }
            boxDisplay
                    .withMaterial(vis.editMat(Block.LIGHT_BLUE_STAINED_GLASS))
                    .withGlowColor(vis.editGlow(new Color(140, 200, 255)))
                    .adjust(boundingBox);
        }
    }

    @Override
    protected void handleRemove() {
        if (targetDisplay != null) {
            targetDisplay.remove();
        }
        if (boxDisplay != null) {
            boxDisplay.remove();
        }
    }
}
