package com.mythicmc.sandboxmc.build.selection.rendering;

import com.mythicmc.sandboxmc.build.selection.SelectionMask;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.support.CardinalDirection;
import net.minestom.server.coordinate.Vec;
import java.util.ArrayList;
import java.util.List;

public final class MaskOutline {
    public record Segment(Vec start, int axis, int length) {}
    private final BuildPlayer player;
    private static final java.util.concurrent.ExecutorService GEOMETRY = java.util.concurrent.Executors.newSingleThreadExecutor(
            Thread.ofPlatform().daemon().name("selection-contours").factory());
    private final java.util.concurrent.CompletableFuture<List<Segment>> geometry;
    private List<Segment> segments;
    private boolean notified;
    private final List<ExtendoLine> lines = new ArrayList<>();
    private int cursor;
    private volatile boolean removed;
    public MaskOutline(BuildPlayer player, SelectionMask mask) {
        this.player = player;
        geometry = java.util.concurrent.CompletableFuture.supplyAsync(() -> contours(mask, () -> removed), GEOMETRY);
    }
    public void tick() {
        if (removed || !geometry.isDone()) return;
        if (segments == null) segments = geometry.join();
        if (!notified && simplified()) {
            player.sendMessage(net.kyori.adventure.text.Component.text("Complex shape: preview shows up to 4096 contour segments; all selected blocks are retained."));
            notified=true;
        }
        // Spread entity creation across ticks and bound client/server preview cost.
        int end = Math.min(Math.min(segments.size(), 4096), cursor + 64);
        for (; cursor < end; cursor++) {
            Segment s = segments.get(cursor);
            CardinalDirection dir = switch (s.axis) { case 0 -> CardinalDirection.EAST; case 1 -> CardinalDirection.UP; default -> CardinalDirection.SOUTH; };
            ExtendoLine line = ExtendoLine.spawn(player.getInstance(), s.start, dir, s.length, player.getPlayer());
            line.editMeta(meta -> { meta.setHasGlowingEffect(true); meta.setGlowColorOverride(player.getCreativeStorage().getSelectionColors().getFullSelection().asRGB()); });
            lines.add(line);
        }
    }
    public boolean simplified() { return segments != null && segments.size() > 4096; }
    public void remove() { removed = true; lines.forEach(ExtendoLine::remove); lines.clear(); }

    public static List<Segment> contours(SelectionMask mask) { return contours(mask, () -> false); }
    private static List<Segment> contours(SelectionMask mask, java.util.function.BooleanSupplier cancelled) {
        List<Segment> result = new ArrayList<>();
        int[] sizes = {mask.sizeX(), mask.sizeY(), mask.sizeZ()};
        for (int axis = 0; axis < 3; axis++) {
            int u = (axis + 1) % 3, v = (axis + 2) % 3;
            int[] p = new int[3];
            for (int a = 0; a <= sizes[u]; a++) for (int b = 0; b <= sizes[v]; b++) {
                if (cancelled.getAsBoolean()) return List.of();
                int run = -1;
                for (int t = 0; t <= sizes[axis]; t++) {
                    p[axis] = t; p[u] = a; p[v] = b;
                    boolean edge = t < sizes[axis] && edge(mask, p, u, v);
                    if (edge && run < 0) run = t;
                    if (!edge && run >= 0) {
                        p[axis] = run;
                        result.add(new Segment(mask.origin().add(p[0], p[1], p[2]), axis, t-run));
                        if (result.size() > 4096) return result;
                        run = -1;
                    }
                }
            }
        }
        return result;
    }
    private static boolean edge(SelectionMask mask, int[] p, int u, int v) {
        boolean a = mask.local(p[0], p[1], p[2]);
        p[u]--; boolean b = mask.local(p[0], p[1], p[2]);
        p[v]--; boolean c = mask.local(p[0], p[1], p[2]);
        p[u]++; boolean d = mask.local(p[0], p[1], p[2]); p[v]++;
        int count = (a?1:0)+(b?1:0)+(c?1:0)+(d?1:0);
        return count == 1 || count == 3 || (count == 2 && a == c);
    }
}
