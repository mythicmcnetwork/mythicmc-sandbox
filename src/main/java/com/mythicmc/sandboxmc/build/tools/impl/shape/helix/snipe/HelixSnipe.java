package com.mythicmc.sandboxmc.build.tools.impl.shape.helix.snipe;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.plot.Plots;
import com.mythicmc.sandboxmc.build.selection.rendering.DisplayCuboid;
import com.mythicmc.sandboxmc.build.tools.impl.shape.helix.HelixTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.helix.HelixToolSettings;
import com.mythicmc.sandboxmc.build.tools.impl.shape.helix.work.HelixGenSettings;
import com.mythicmc.sandboxmc.build.tools.snipe.ToolSnipe;
import com.mythicmc.sandboxmc.build.tools.snipe.quick.TargetBlockDisplay;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.SnipeVisibility;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;

public class HelixSnipe extends ToolSnipe<HelixToolSettings> {
    private TargetBlockDisplay targetDisplay;
    private DisplayCuboid boxDisplay;

    public HelixSnipe(BuildPlayer player) {
        super(player);
    }

    @Override
    protected void handleTick(BlockVec target, HelixToolSettings settings) {
        SnipeVisibility vis = player.getSnipe().getVisibility();

        if (targetDisplay == null) {
            targetDisplay = new TargetBlockDisplay(this)
                    .withMaterial(vis.editMat(Material.LIME_STAINED_GLASS))
                    .withGlowColor(vis.editGlow(HelixTool.COLOR));
            Plots.context(player.getPlayer()).spawn(targetDisplay, target.asVec().asPos());
        }

        if (!vis.isVisible() && boxDisplay != null) {
            boxDisplay.remove();
            boxDisplay = null;
        }

        if (vis.isVisible()) {
            BoundingBox boundingBox = HelixGenSettings.boundingBox(target, settings.getRadius(), settings.getHeight(), settings.getThickness(),
                    settings.getRotationMode().axis(player, settings.getCustomAngle()));
            if (boxDisplay == null) {
                boxDisplay = DisplayCuboid.spawn(instance, boundingBox, getOwner());
            }
            boxDisplay
                    .withMaterial(vis.editMat(Block.LIME_STAINED_GLASS))
                    .withGlowColor(vis.editGlow(HelixTool.COLOR))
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
