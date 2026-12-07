package com.mythicmc.sandboxmc.build.tools.snipe;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.selection.rendering.DisplayCuboid;
import com.mythicmc.sandboxmc.build.tools.snipe.quick.TargetBlockDisplay;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.SnipeVisibility;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.color.Color;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;

import java.util.function.BiFunction;

/** Previews a shape as the targeted block plus a glass box around what it will fill. */
public final class BoxSnipe<S> extends ToolSnipe<S> {
    private final Material targetMaterial;
    private final Color targetGlow;
    private final Block boxBlock;
    private final Color boxGlow;
    private final BiFunction<BlockVec, S, BoundingBox> box;

    private TargetBlockDisplay targetDisplay;
    private DisplayCuboid boxDisplay;

    public BoxSnipe(BuildPlayer player, Material targetMaterial, Color targetGlow, Block boxBlock, Color boxGlow,
                    BiFunction<BlockVec, S, BoundingBox> box) {
        super(player);
        this.targetMaterial = targetMaterial;
        this.targetGlow = targetGlow;
        this.boxBlock = boxBlock;
        this.boxGlow = boxGlow;
        this.box = box;
    }

    @Override
    protected void handleTick(BlockVec target, S settings) {
        SnipeVisibility vis = player.getSnipe().getVisibility();
        if (targetDisplay == null) {
            targetDisplay = new TargetBlockDisplay(this)
                    .withMaterial(vis.editMat(targetMaterial))
                    .withGlowColor(vis.editGlow(targetGlow));
            targetDisplay.setInstance(instance);
        }
        if (!vis.isVisible()) {
            if (boxDisplay != null) {
                boxDisplay.remove();
                boxDisplay = null;
            }
            return;
        }
        BoundingBox boundingBox = box.apply(target, settings);
        if (boxDisplay == null) {
            boxDisplay = DisplayCuboid.spawn(instance, boundingBox, getOwner());
        }
        boxDisplay.withMaterial(vis.editMat(boxBlock)).withGlowColor(vis.editGlow(boxGlow)).adjust(boundingBox);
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
