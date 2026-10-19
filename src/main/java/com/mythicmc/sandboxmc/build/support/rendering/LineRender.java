package com.mythicmc.sandboxmc.build.support.rendering;

import com.mythicmc.sandboxmc.build.selection.rendering.ExtendoLine;
import net.minestom.server.color.Color;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.metadata.display.ItemDisplayMeta;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import org.jetbrains.annotations.Nullable;

public class LineRender extends ItemDisplayEntity {
    private Point a;
    private Point b;

    private double size = ExtendoLine.PARTS_THICKNESS;

    // Non-null makes the line a private preview visible only to this player.
    private final @Nullable Player owner;

    public LineRender(Point a, Point b) {
        this(a, b, null);
    }

    public LineRender(Point a, Point b, @Nullable Player owner) {
        this.owner = owner;
        if (owner != null) {
            setAutoViewable(false);
        }

        ItemDisplayMeta meta = getEntityMeta();
        meta.setItemStack(ItemStack.of(Material.BLUE_STAINED_GLASS));
        meta.setPosRotInterpolationDuration(1);
        meta.setTransformationInterpolationDuration(1);

        adjust(a, b);
    }

    @Override
    public void spawn() {
        if (owner != null) {
            addViewer(owner);
        }
    }

    public LineRender withMaterial(Material material) {
        getEntityMeta().setItemStack(ItemStack.of(material));
        return this;
    }

    // Line thickness in blocks.
    public LineRender withThickness(double thickness) {
        this.size = thickness;
        Point currentA = a;
        Point currentB = b;
        this.a = null;
        this.b = null;
        adjust(currentA, currentB);
        return this;
    }

    public LineRender withGlowColor(@Nullable Color color) {
        ItemDisplayMeta meta = getEntityMeta();
        if (color == null) {
            meta.setHasGlowingEffect(false);
        } else {
            meta.setHasGlowingEffect(true);
            meta.setGlowColorOverride(color.asRGB());
        }
        return this;
    }

    public void adjust(Point a, Point b) {
        if (a.equals(this.a) && b.equals(this.b)) {
            return;
        }

        this.a = a;
        this.b = b;

        ItemDisplayMeta meta = getEntityMeta();
        meta.setTransformationInterpolationStartDelta(0);

        double length = a.distance(b);

        meta.setScale(new Vec(size, size, length));

        Vec natural = new Vec(0, 0, 1);
        Vec desired = b.asVec().sub(a).normalize();

        double angle = natural.angle(desired);
        if (angle < Vec.EPSILON || angle > Math.PI - Vec.EPSILON) {
            // Already along Z: reset to identity, the entity may be pooled and hold a stale rotation.
            meta.setLeftRotation(new float[]{0, 0, 0, 1});
        } else {
            Vec axis = natural.cross(desired).normalize();
            double half = angle / 2.0;
            double sin = Math.sin(half);
            float qx = (float) (axis.x() * sin);
            float qy = (float) (axis.y() * sin);
            float qz = (float) (axis.z() * sin);
            float qw = (float) Math.cos(half);
            meta.setLeftRotation(new float[]{qx, qy, qz, qw});
        }

        Pos newPos = new Pos(a.add(desired.mul(length / 2)));
        if (instance == null) {
            position = newPos;
        } else {
            teleport(newPos);
        }
    }

    public static LineRender spawn(Instance instance, Point a, Point b) {
        return spawn(instance, a, b, null);
    }

    public static LineRender spawn(Instance instance, Point a, Point b, @Nullable Player owner) {
        LineRender render = new LineRender(a, b, owner);
        render.setInstance(instance);
        return render;
    }
}
