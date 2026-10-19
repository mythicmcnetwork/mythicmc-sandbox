package com.mythicmc.sandboxmc.region;

import module java.base;

import net.minestom.server.coordinate.Vec;

/**
 * Points tracing a {@link RegionBox}'s shape for a particle preview: a cuboid's twelve edges, a sphere's three great
 * ellipses plus two latitude rings, a cylinder's top and bottom ellipses plus four upright lines. Points are spread
 * evenly over the total length, at most {@code budget} of them, never closer than {@link #MIN_STEP}.
 */
public final class RegionOutline {

    static final double MIN_STEP = 0.25;

    private sealed interface Stroke {
        double length();

        Vec at(double t);
    }

    private record Line(Vec from, Vec to) implements Stroke {
        public double length() {
            return from.distance(to);
        }

        public Vec at(double t) {
            return from.add(to.sub(from).mul(t));
        }
    }

    /** {@code center + u cos(θ) + v sin(θ)}. */
    private record Ellipse(Vec center, Vec u, Vec v) implements Stroke {
        public double length() {
            double a = u.length(), b = v.length();
            double h = Math.pow(a - b, 2) / Math.pow(a + b, 2);
            return Math.PI * (a + b) * (1 + 3 * h / (10 + Math.sqrt(4 - 3 * h)));
        }

        public Vec at(double t) {
            double angle = t * Math.PI * 2;
            return center.add(u.mul(Math.cos(angle))).add(v.mul(Math.sin(angle)));
        }
    }

    private RegionOutline() {
    }

    public static void draw(RegionBox box, int budget, Consumer<Vec> out) {
        List<Stroke> strokes = strokes(box);
        double total = 0;
        for (Stroke stroke : strokes) {
            total += stroke.length();
        }
        double step = Math.max(MIN_STEP, total / Math.max(1, budget));
        for (Stroke stroke : strokes) {
            boolean closed = stroke instanceof Ellipse;
            int count = Math.max(closed ? 8 : 1, (int) Math.ceil(stroke.length() / step));
            int last = closed ? count - 1 : count;
            for (int i = 0; i <= last; i++) {
                out.accept(stroke.at((double) i / count));
            }
        }
    }

    private static List<Stroke> strokes(RegionBox box) {
        double x0 = box.minX(), y0 = box.minY(), z0 = box.minZ();
        double x1 = box.maxX() + 1, y1 = box.maxY() + 1, z1 = box.maxZ() + 1;
        Vec center = new Vec((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2);
        Vec rx = new Vec((x1 - x0) / 2, 0, 0), ry = new Vec(0, (y1 - y0) / 2, 0), rz = new Vec(0, 0, (z1 - z0) / 2);
        List<Stroke> out = new ArrayList<>();
        switch (box.effectiveShape()) {
            case CUBOID -> {
                double[] xs = {x0, x1}, ys = {y0, y1}, zs = {z0, z1};
                for (double y : ys) {
                    for (double z : zs) {
                        out.add(new Line(new Vec(x0, y, z), new Vec(x1, y, z)));
                    }
                }
                for (double x : xs) {
                    for (double z : zs) {
                        out.add(new Line(new Vec(x, y0, z), new Vec(x, y1, z)));
                    }
                }
                for (double x : xs) {
                    for (double y : ys) {
                        out.add(new Line(new Vec(x, y, z0), new Vec(x, y, z1)));
                    }
                }
            }
            case SPHERE -> {
                out.add(new Ellipse(center, rx, rz));
                out.add(new Ellipse(center, rx, ry));
                out.add(new Ellipse(center, rz, ry));
                double lift = 0.6, shrink = Math.sqrt(1 - lift * lift);
                out.add(new Ellipse(center.add(ry.mul(lift)), rx.mul(shrink), rz.mul(shrink)));
                out.add(new Ellipse(center.sub(ry.mul(lift)), rx.mul(shrink), rz.mul(shrink)));
            }
            case CYLINDER -> {
                Vec bottom = new Vec(center.x(), y0, center.z()), top = new Vec(center.x(), y1, center.z());
                out.add(new Ellipse(bottom, rx, rz));
                out.add(new Ellipse(top, rx, rz));
                for (Vec side : List.of(rx, rx.neg(), rz, rz.neg())) {
                    out.add(new Line(bottom.add(side), top.add(side)));
                }
            }
        }
        return out;
    }
}
