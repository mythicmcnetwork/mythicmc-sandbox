package com.mythicmc.sandboxmc.build.tools.impl.shape.torus.snipe;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.selection.rendering.DisplayCuboid;
import com.mythicmc.sandboxmc.build.tools.impl.shape.torus.TorusTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.torus.TorusToolSettings;
import com.mythicmc.sandboxmc.build.tools.snipe.ToolSnipe;
import com.mythicmc.sandboxmc.build.tools.snipe.quick.TargetBlockDisplay;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.SnipeVisibility;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.color.Color;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;

public class TorusSnipe extends ToolSnipe<TorusToolSettings> {
    private final TorusTool tool;

    private TargetBlockDisplay targetDisplay;
    private DisplayCuboid boxDisplay;

    public TorusSnipe(BuildPlayer player, TorusTool tool) {
        super(player);
        this.tool = tool;
    }

    @Override
    protected void handleTick(BlockVec target, TorusToolSettings settings) {
        SnipeVisibility vis = player.getSnipe().getVisibility();

        if (targetDisplay == null) {
            targetDisplay = new TargetBlockDisplay(this)
                    .withMaterial(vis.editMat(Material.MAGENTA_STAINED_GLASS))
                    .withGlowColor(vis.editGlow(new Color(220, 100, 220)));
            targetDisplay.setInstance(instance);
        }

        if (!vis.isVisible() && boxDisplay != null) {
            boxDisplay.remove();
            boxDisplay = null;
        }

        if (vis.isVisible()) {
            int outer = (int) settings.getRadius() + (int) settings.getTube();
            int tube = (int) settings.getTube();
            int spanXZ = outer * 2 + 1;
            int spanY = tube * 2 + 1;
            Vec bbStart = target.asVec().sub(outer, tube, outer);
            BoundingBox boundingBox = new BoundingBox(spanXZ, spanY, spanXZ, bbStart);
            if (boxDisplay == null) {
                boxDisplay = DisplayCuboid.spawn(instance, boundingBox, getOwner());
            }
            boxDisplay
                    .withMaterial(vis.editMat(Block.MAGENTA_STAINED_GLASS))
                    .withGlowColor(vis.editGlow(new Color(224, 140, 224)))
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
