package com.mythicmc.sandboxmc.build.tools.impl.shape.sphere.snipe;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.tools.snipe.ToolSnipe;
import com.mythicmc.sandboxmc.build.tools.snipe.quick.SphereDisplay;
import com.mythicmc.sandboxmc.build.tools.snipe.quick.TargetBlockDisplay;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.SnipeVisibility;
import net.minestom.server.color.Color;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.item.Material;

import java.util.function.BooleanSupplier;

/** Sphere and dome preview: the targeted block plus a glass sphere of the tool's radius. */
public class SphereSnipe<S extends SphereSnipeSettings> extends ToolSnipe<S> {
    private static final Material MATERIAL = Material.BLUE_STAINED_GLASS;
    private static final Color GLOW_COLOR = new Color(0, 0, 255);

    private final BooleanSupplier animate;
    private TargetBlockDisplay targetDisplay;
    private SphereDisplay sphereDisplay;

    public SphereSnipe(BuildPlayer player, BooleanSupplier animate) {
        super(player);
        this.animate = animate;
    }

    @Override
    protected void handleTick(BlockVec target, S settings) {
        SnipeVisibility vis = player.getSnipe().getVisibility();
        if (targetDisplay == null) {
            targetDisplay = new TargetBlockDisplay(this)
                    .withMaterial(vis.editMat(MATERIAL))
                    .withGlowColor(vis.editGlow(GLOW_COLOR));
            targetDisplay.setInstance(instance);
        }
        if (!vis.isVisible()) {
            if (sphereDisplay != null) {
                sphereDisplay.remove();
                sphereDisplay = null;
            }
            return;
        }
        if (sphereDisplay == null) {
            sphereDisplay = new SphereDisplay(instance, getOwner());
        }
        sphereDisplay
                .withMaterial(vis.editMat(MATERIAL))
                .withGlowColor(vis.editGlow(GLOW_COLOR))
                .update(target, settings.getRadius() + 0.5, !settings.isEven(), animate.getAsBoolean());
    }

    @Override
    protected void handleRemove() {
        if (targetDisplay != null) {
            targetDisplay.remove();
            targetDisplay = null;
        }
        if (sphereDisplay != null) {
            sphereDisplay.remove();
        }
    }
}
