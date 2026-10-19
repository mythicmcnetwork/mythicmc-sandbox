package com.mythicmc.sandboxmc.build.tools.snipe.prebuilt;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.menu.preferences.common.radius.RadiusSettings;
import com.mythicmc.sandboxmc.build.menu.preferences.common.snipeshape.SnipeShapePref;
import com.mythicmc.sandboxmc.build.tools.CreativeTool;
import com.mythicmc.sandboxmc.build.tools.snipe.ToolSnipe;
import com.mythicmc.sandboxmc.build.tools.snipe.quick.QuickDisplay;
import com.mythicmc.sandboxmc.build.tools.snipe.quick.TargetBlockDisplay;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.SnipeVisibility;
import com.mythicmc.sandboxmc.build.tools.snipe.shape.SnipeShape;
import net.minestom.server.color.Color;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.item.Material;

public class BasicShapeSnipe<Settings extends RadiusSettings, Preferences extends SnipeShapePref> extends ToolSnipe<Settings> {
    private final CreativeTool<Settings, Preferences> tool;

    private TargetBlockDisplay targetDisplay;
    private QuickDisplay shapeDisplay;

    private SnipeShape snipeShape;

    private final Material material;
    private final Color glowColor;

    public BasicShapeSnipe(BuildPlayer player, CreativeTool<Settings, Preferences> tool, Material material, Color glowColor) {
        super(player);
        this.tool = tool;
        this.material = material;
        this.glowColor = glowColor;
    }

    @Override
    protected void handleTick(BlockVec target, Settings settings) {
        Preferences preferences = tool.getPlayerBound(player);
        SnipeVisibility visibility = player.getSnipe().getVisibility();

        Material material = this.material;
        Color glowColor = visibility == SnipeVisibility.GLOWING ? this.glowColor : null;
        if (visibility == SnipeVisibility.DESATURATED) {
            material = Material.WHITE_STAINED_GLASS;
        }

        if (targetDisplay == null) {
            targetDisplay = new TargetBlockDisplay(this).withMaterial(material);
            targetDisplay.setInstance(instance);
        }
        targetDisplay.withMaterial(material);
        targetDisplay.withGlowColor(glowColor);

        SnipeShape prefShape = visibility == SnipeVisibility.INVISIBLE
                ? SnipeShape.NONE
                : preferences.getSnipeShape();
        if (this.snipeShape != prefShape) {
            if (shapeDisplay != null) {
                shapeDisplay.remove();
                shapeDisplay = null;
            }
            this.snipeShape = prefShape;
        }

        if (shapeDisplay == null) {
            shapeDisplay = snipeShape.createQuickDisplay(instance, getOwner());
        }

        shapeDisplay.withMaterial(material);
        shapeDisplay.withGlowColor(glowColor);

        double radius = settings.getRadius();
        shapeDisplay.update(target, radius, true, false);
    }

    @Override
    protected void handleRemove() {
        if (targetDisplay != null) {
            targetDisplay.remove();
            targetDisplay = null;
        }

        if (shapeDisplay != null) {
            shapeDisplay.remove();
        }
    }
}
