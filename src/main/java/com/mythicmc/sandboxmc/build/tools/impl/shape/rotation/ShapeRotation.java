package com.mythicmc.sandboxmc.build.tools.impl.shape.rotation;

import com.mythicmc.sandboxmc.core.gui.listing.cycle.CycleLabelable;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.item.Material;

/** Which way a shape tool (Spike, Helix) grows from its snipe target. Saved by name on the tool item. */
public enum ShapeRotation implements CycleLabelable {
    NONE("none", Material.IRON_INGOT),
    FACING("facing", Material.COMPASS),
    CUSTOM("custom", Material.CLOCK);

    private final String key;
    private final Material icon;

    ShapeRotation(String key, Material icon) {
        this.key = key;
        this.icon = icon;
    }

    @Override
    public String label() {
        return Strings.text("build.tools.impl.shape.rotation.shape-rotation." + key + ".name");
    }

    @Override
    public String subLabel() {
        return Strings.text("build.tools.impl.shape.rotation.shape-rotation." + key + ".sub-label");
    }

    public ItemBuilder2 getIcon() {
        return MenuStack.of(icon);
    }

    /** The unit axis the shape grows along. Custom tilts away from up by {@code customAngle} degrees, toward where the player looks. */
    public Vec axis(BuildPlayer player, double customAngle) {
        Vec up = new Vec(0, 1, 0);
        if (this == NONE) {
            return up;
        }
        Vec look = player.getPlayer().getPosition().direction();
        if (this == FACING) {
            Vec toward = look.mul(-1); // out of the surface, back toward the player
            return toward.lengthSquared() < 1.0e-6 ? up : toward.normalize();
        }
        double theta = Math.toRadians(customAngle);
        Vec horizontal = new Vec(look.x(), 0, look.z());
        if (horizontal.lengthSquared() < 1.0e-6) {
            horizontal = new Vec(0, 0, 1);
        }
        horizontal = horizontal.normalize();
        Vec dir = up.mul(Math.cos(theta)).add(horizontal.mul(Math.sin(theta)));
        return dir.lengthSquared() < 1.0e-6 ? up : dir.normalize();
    }
}
