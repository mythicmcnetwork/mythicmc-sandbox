package com.mythicmc.sandboxmc.build.tools.impl.path;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.support.ChangeTracker;
import com.mythicmc.sandboxmc.build.support.rendering.ItemDisplayEntity;
import com.mythicmc.sandboxmc.build.support.rendering.LineRender;
import com.mythicmc.sandboxmc.plot.PlotContext;
import net.minestom.server.color.Color;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.metadata.display.ItemDisplayMeta;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;

// Passive preview: PathTool owns the lifecycle and drives it each tick. The entity is an invisible anchor
// so BuildPlayer can track the markers and bars under one attachment key and tear them down together.
public final class PathPreview extends ItemDisplayEntity {
    public static final Color COLOR = new Color(0xE0, 0x8A, 0x4B);
    private static final Material LINE_MATERIAL = Material.COPPER_BLOCK;
    private static final double THICKNESS = 0.15;

    private final Player owner;
    private final List<EndMarker> markers = new ArrayList<>();
    private final List<LineRender> segments = new ArrayList<>();

    public PathPreview(BuildPlayer player) {
        this.owner = player.getPlayer();

        ItemDisplayMeta meta = getEntityMeta();
        meta.setItemStack(ItemStack.AIR);
        updateViewableRule(viewer -> viewer == owner);
    }

    public void spawnInto(PlotContext context, Pos at) {
        context.spawn(this, at);
    }

    public void update(PlotContext context, List<Point> points) {
        syncMarkers(context, points);
        syncSegments(context, points);
    }

    private void syncMarkers(PlotContext context, List<Point> points) {
        while (markers.size() > points.size()) {
            markers.removeLast().remove();
        }
        while (markers.size() < points.size()) {
            EndMarker marker = new EndMarker(owner);
            markers.add(marker);
            context.spawn(marker, center(points.get(markers.size() - 1)).asPos());
        }
        for (int i = 0; i < points.size(); ++i) {
            markers.get(i).showAt(center(points.get(i)));
        }
    }

    private void syncSegments(PlotContext context, List<Point> points) {
        int wanted = Math.max(0, points.size() - 1);

        while (segments.size() > wanted) {
            segments.removeLast().remove();
        }
        while (segments.size() < wanted) {
            int index = segments.size();
            Point a = center(points.get(index));
            Point b = center(points.get(index + 1));

            LineRender line = new LineRender(a, b, owner);
            line.withMaterial(LINE_MATERIAL);
            line.withGlowColor(COLOR);
            line.withThickness(THICKNESS);
            segments.add(line);
            // Its own position, not the segment's start: LineRender centres the bar on the midpoint of a and b
            // while still instance-less, so spawning at the start would slide the bar half a length off.
            context.spawn(line, line.getPosition());
        }
        for (int i = 0; i < wanted; ++i) {
            segments.get(i).adjust(center(points.get(i)), center(points.get(i + 1)));
        }
    }

    @Override
    public void remove() {
        markers.forEach(EndMarker::remove);
        markers.clear();
        segments.forEach(LineRender::remove);
        segments.clear();
        super.remove();
    }

    private static Point center(Point blockPos) {
        return new Vec(blockPos.blockX() + 0.5, blockPos.blockY() + 0.5, blockPos.blockZ() + 0.5);
    }

    private static final class EndMarker extends ItemDisplayEntity {
        private static final ItemStack ITEM = ItemStack.of(Material.COPPER_BULB);

        private final ChangeTracker<Pos> positionTracker = new ChangeTracker<>();

        private EndMarker(Player owner) {
            ItemDisplayMeta meta = getEntityMeta();
            meta.setItemStack(ITEM);
            meta.setScale(new Vec(0.3));
            meta.setGlowColorOverride(COLOR.asRGB());
            meta.setHasGlowingEffect(true);
            meta.setPosRotInterpolationDuration(1);

            updateViewableRule(viewer -> viewer == owner);
        }

        private void showAt(Point pos) {
            positionTracker.acceptIfChanged(pos.asPos(), this::teleport);
        }
    }
}
