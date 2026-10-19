package com.mythicmc.sandboxmc.build.tools.impl.shape.spike.snipe;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.support.GlobalMinestomTicker;
import com.mythicmc.sandboxmc.build.support.joml.JomlUtils;
import com.mythicmc.sandboxmc.build.support.rendering.LineRender;
import com.mythicmc.sandboxmc.build.tools.impl.shape.spike.SpikeTool;
import com.mythicmc.sandboxmc.build.tools.impl.shape.spike.SpikeToolSettings;
import com.mythicmc.sandboxmc.build.tools.snipe.ToolSnipe;
import com.mythicmc.sandboxmc.build.tools.snipe.quick.TargetBlockDisplay;
import com.mythicmc.sandboxmc.build.tools.snipe.settings.SnipeVisibility;
import net.minestom.server.color.Color;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Entity;
import net.minestom.server.item.Material;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class SpikeSnipe extends ToolSnipe<SpikeToolSettings> {
    private final SpikeTool tool;

    private TargetBlockDisplay targetDisplay;
    private final Map<Vertex, Vec> vertexPositions = new HashMap<>();
    private final Map<Edge, LineRender> edges = new HashMap<>();

    private static final int VERTICALS = 8;
    private static final int MIN_RINGS = 3;
    private static final int MAX_RINGS = 6;

    private static final Material MATERIAL = Material.BROWN_STAINED_GLASS;
    private static final Color GLOW_COLOR = new Color(190, 130, 80);

    public SpikeSnipe(BuildPlayer player, SpikeTool tool) {
        super(player);
        this.tool = tool;
    }

    @Override
    protected void handleTick(BlockVec target, SpikeToolSettings settings) {
        SnipeVisibility vis = player.getSnipe().getVisibility();

        if (targetDisplay == null) {
            targetDisplay = new TargetBlockDisplay(this)
                    .withMaterial(vis.editMat(MATERIAL))
                    .withGlowColor(vis.editGlow(GLOW_COLOR));
            targetDisplay.setInstance(instance);
        }

        if (!vis.isVisible()) {
            vertexPositions.clear();
            edges.values().forEach(Entity::remove);
            edges.clear();
            return;
        }

        Vec base = target.asVec().add(0.5, 0.5, 0.5);
        double baseRadius = settings.getRadius() + (settings.isCentered() ? 0.5 : 1.0);
        double height = settings.getHeight();
        double exp = 1.0 / Math.max(0.1, settings.getChunkiness());
        boolean animate = tool.getPlayerBound(player).isAnimatePreview();
        double animRad = animate ? GlobalMinestomTicker.getTick() * 0.05 * Math.PI * 2 * 0.1 : 0.0;

        Vec axis = SpikeTool.resolveAxis(settings, player);
        Quaternionf orient = new Quaternionf().rotationTo(
                new Vector3f(0, 1, 0),
                new Vector3f((float) axis.x(), (float) axis.y(), (float) axis.z()));

        int rings = Math.max(MIN_RINGS, Math.min(MAX_RINGS, (int) Math.round(height / 2.0) + 2));

        Set<Vertex> relevant = new HashSet<>();
        for (int r = 0; r < rings; r++) {
            for (int v = 0; v < VERTICALS; v++) {
                Vertex vertex = new Vertex(r, v);
                vertexPositions.put(vertex, computePosition(r, v, rings, base, baseRadius, height, exp, animRad, orient));
                relevant.add(vertex);
            }
        }
        Set<Vertex> stale = new HashSet<>(vertexPositions.keySet());
        stale.removeAll(relevant);
        stale.forEach(vertexPositions::remove);

        Set<Edge> wanted = new HashSet<>();
        for (int r = 0; r < rings; r++) {
            boolean ringVisible = ringRadius(r, rings, baseRadius, exp) >= 0.75;
            for (int v = 0; v < VERTICALS; v++) {
                Vertex vertex = new Vertex(r, v);
                if (ringVisible) {
                    wanted.add(new Edge(vertex, new Vertex(r, (v + 1) % VERTICALS)));
                }
                if (r < rings - 1) {
                    wanted.add(new Edge(vertex, new Vertex(r + 1, v)));
                }
            }
        }

        for (Edge edge : wanted) {
            Vec posA = vertexPositions.get(edge.a());
            Vec posB = vertexPositions.get(edge.b());
            if (posA == null || posB == null) {
                continue;
            }
            LineRender render = edges.computeIfAbsent(edge, key -> LineRender.spawn(instance, posA, posB, getOwner()));
            render.withMaterial(vis.editMat(MATERIAL)).withGlowColor(vis.editGlow(GLOW_COLOR)).adjust(posA, posB);
        }
        edges.entrySet().removeIf(entry -> {
            if (!wanted.contains(entry.getKey())) {
                entry.getValue().remove();
                return true;
            }
            return false;
        });
    }

    private double ringRadius(int ring, int rings, double baseRadius, double exp) {
        double frac = rings <= 1 ? 0.0 : (double) ring / (rings - 1);
        return baseRadius * Math.pow(Math.max(0.0, 1.0 - frac), exp);
    }

    private Vec computePosition(int ring, int v, int rings, Vec base, double baseRadius, double height,
                                double exp, double animRad, Quaternionf orient) {
        double frac = rings <= 1 ? 0.0 : (double) ring / (rings - 1);
        double dy = frac * height;
        double radius = baseRadius * Math.pow(Math.max(0.0, 1.0 - frac), exp);
        double radY = ((double) v / VERTICALS) * (Math.PI * 2) + animRad + Math.PI / 8;

        Vector3f local = new Matrix4f()
                .rotateY((float) radY)
                .transformPosition(new Vector3f(0, (float) dy, (float) radius));
        orient.transform(local); // reorient the upward cone onto the spike's real axis
        return JomlUtils.unthreef(local).add(base);
    }

    @Override
    protected void handleRemove() {
        if (targetDisplay != null) {
            targetDisplay.remove();
            targetDisplay = null;
        }
        vertexPositions.clear();
        edges.values().forEach(Entity::remove);
        edges.clear();
    }

    private record Vertex(int ring, int vertical) {}
    private record Edge(Vertex a, Vertex b) {}
}
