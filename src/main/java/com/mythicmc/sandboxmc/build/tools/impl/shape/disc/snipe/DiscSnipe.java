package com.mythicmc.sandboxmc.build.tools.impl.shape.disc.snipe;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.selection.rendering.DisplayCuboid;
import com.mythicmc.sandboxmc.build.tools.impl.shape.disc.DiscTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.disc.DiscToolSettings;
import com.mythicmc.sandboxmc.build.tools.snipe.ToolSnipe;
import com.mythicmc.sandboxmc.build.tools.snipe.quick.TargetBlockDisplay;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.SnipeVisibility;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.color.Color;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;

public class DiscSnipe extends ToolSnipe<DiscToolSettings> {
    private final DiscTool tool;

    private TargetBlockDisplay targetDisplay;
    private DisplayCuboid boxDisplay;

    public DiscSnipe(BuildPlayer player, DiscTool tool) {
        super(player);
        this.tool = tool;
    }

    @Override
    protected void handleTick(BlockVec target, DiscToolSettings settings) {
        SnipeVisibility vis = player.getSnipe().getVisibility();

        if (targetDisplay == null) {
            targetDisplay = new TargetBlockDisplay(this)
                    .withMaterial(vis.editMat(Material.CYAN_STAINED_GLASS))
                    .withGlowColor(vis.editGlow(new Color(0, 200, 200)));
            targetDisplay.setInstance(instance);
        }

        if (!vis.isVisible() && boxDisplay != null) {
            boxDisplay.remove();
            boxDisplay = null;
        }

        if (vis.isVisible()) {
            int radius = (int) settings.getRadius();
            int side = radius * 2 + 1;
            Vec bbStart = target.asVec().sub(radius, 0, radius);
            BoundingBox boundingBox = new BoundingBox(side, 1, side, bbStart);
            if (boxDisplay == null) {
                boxDisplay = DisplayCuboid.spawn(instance, boundingBox, getOwner());
            }
            boxDisplay
                    .withMaterial(vis.editMat(Block.CYAN_STAINED_GLASS))
                    .withGlowColor(vis.editGlow(new Color(84, 224, 224)))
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
