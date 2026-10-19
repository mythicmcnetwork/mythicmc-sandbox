package com.mythicmc.sandboxmc.build.tools.impl.selection.regular;

import com.mythicmc.sandboxmc.build.support.ColorUtils;
import com.mythicmc.sandboxmc.build.support.BoundingBoxUtils;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.support.ChangeTracker;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.color.Color;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.metadata.display.ItemDisplayMeta;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

// Glowing marker on the aimed selection corner. Passive: SelectionTool.updateCornerGrabs owns its lifecycle
// and drives it with showAt/hide. It must not self-remove: two independent raycasts disagreed on alternating
// ticks and made it respawn forever (the blink).
public class CornerGrabPreview extends Entity {
    public static final Material MATERIAL = Material.LIME_CONCRETE;

    private final ChangeTracker<Pos> positionTracker = new ChangeTracker<>();
    private final ItemStack shownItem;
    private boolean shown = true;

    public CornerGrabPreview(BuildPlayer player, BoundingBox cuboid) {
        super(EntityType.ITEM_DISPLAY);

        Color color = player.getCreativeStorage().getSelectionColors().getFullSelection();

        ItemDisplayMeta meta = (ItemDisplayMeta) getEntityMeta();

        Material material = ColorUtils.closestConcrete(color);
        this.shownItem = ItemStack.of(material);
        meta.setItemStack(shownItem);

        meta.setHasNoGravity(true);

        meta.setGlowColorOverride(color.asRGB());
        meta.setHasGlowingEffect(true);

        meta.setTransformationInterpolationDuration(1);

        double scale = getScale(cuboid);
        meta.setScale(new Vec(scale));

        meta.setOnFire(true);

        updateViewableRule(p -> p == player.getPlayer());
    }

    // Only teleports when the corner changed, so a steadily aimed corner does not restart interpolation.
    public void showAt(Vec pos) {
        if (!shown) {
            ((ItemDisplayMeta) getEntityMeta()).setItemStack(shownItem);
            shown = true;
        }
        positionTracker.acceptIfChanged(pos.asPos(), this::teleport);
    }

    public void hide() {
        if (shown) {
            ((ItemDisplayMeta) getEntityMeta()).setItemStack(ItemStack.AIR);
            shown = false;
        }
    }

    private static double getScale(BoundingBox cuboid) {
        if (BoundingBoxUtils.volumeRounded(cuboid) == 1) {
            return 0.25;
        } else {
            return 0.45;
        }
    }
}
