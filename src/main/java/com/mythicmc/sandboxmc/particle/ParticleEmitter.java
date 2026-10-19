package com.mythicmc.sandboxmc.particle;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.network.packet.server.play.ParticlePacket;
import net.minestom.server.particle.Particle;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Turns a {@link ParticleSpec} into packets and broadcasts them. Stateless, so safe from any tick thread. {@code tick} animates
 * rotating shapes (any rising value, 0 for a one-shot).
 *
 * <p>Geometric shapes are many single particles at exact offsets, capped; spread shapes are one packet the client scatters.</p>
 */
public final class ParticleEmitter {

    private static final int MAX_POINTS = 48;
    private static final double TWO_PI = Math.PI * 2;
    private static final java.util.Map<Player, ParticleBudget> BUDGETS = new java.util.WeakHashMap<>();

    private ParticleEmitter() {
    }

    public static void emit(Instance instance, Pos center, ParticleSpec spec, long tick) {
        if (instance == null || center == null || spec == null) {
            return;
        }
        emit(instance.getPlayers(), center, spec, tick);
    }

    public static void emit(Collection<? extends Player> viewers, Pos center, ParticleSpec spec, long tick) {
        if (viewers == null || viewers.isEmpty() || center == null || spec == null) {
            return;
        }
        List<ParticlePacket> packets = packets(center, spec.bounded(), tick);
        for (Player viewer : viewers) {
            long now = System.nanoTime();
            ParticleBudget budget;
            synchronized (BUDGETS) {
                budget = BUDGETS.computeIfAbsent(viewer, ignored -> new ParticleBudget(now));
            }
            int granted = budget.take(packets.size(), now);
            for (int i = 0; i < granted; i++) {
                viewer.sendPacket(packets.get(i * packets.size() / granted));
            }
        }
    }

    private static List<ParticlePacket> packets(Pos center, ParticleSpec spec, long tick) {
        Particle particle = spec.toParticle();
        ParticleShape shape = spec.shapeEnum();
        double cx = center.x(), cy = center.y(), cz = center.z();
        List<ParticlePacket> out = new ArrayList<>();

        switch (shape.kind()) {
            case TRAIL -> out.add(new ParticlePacket(particle,
                    cx, cy + 0.15, cz, 0.08f, 0.08f, 0.08f, (float) spec.speed, Math.max(1, spec.count)));
            case SPREAD -> out.add(spread(particle, shape, cx, cy, cz, spec));
            case GEOMETRIC -> {
                double[][] points = geometry(shape, spec, tick);
                for (double[] p : points) {
                    out.add(new ParticlePacket(particle, cx + p[0], cy + p[1], cz + p[2], 0f, 0f, 0f, 0f, 1));
                }
            }
        }
        return out;
    }

    private static ParticlePacket spread(Particle particle, ParticleShape shape, double cx, double cy, double cz, ParticleSpec spec) {
        int count = Math.max(1, spec.count);
        double r = Math.max(0.1, spec.radius);
        return switch (shape) {
            case BURST -> new ParticlePacket(particle, cx, cy + 1.0, cz,
                    (float) r, (float) r, (float) r, Math.max(0.05f, (float) spec.speed), count);
            case FOUNTAIN -> new ParticlePacket(particle, cx, cy + 0.2, cz,
                    (float) (r * 0.3), 0.01f, (float) (r * 0.3), Math.max(0.2f, (float) spec.speed), count);
            default -> new ParticlePacket(particle, cx, cy + 1.0, cz,
                    0.05f, 0.05f, 0.05f, (float) spec.speed, count);
        };
    }

    private static double[][] geometry(ParticleShape shape, ParticleSpec spec, long tick) {
        int n = Math.min(MAX_POINTS, Math.max(1, spec.count));
        double r = spec.radius <= 0 ? 0.7 : spec.radius;
        double rot = tick * 0.12;

        return switch (shape) {
            case CIRCLE -> ring(n, r, 1.0, rot);
            case HALO -> ring(n, r, 2.2, rot);
            case ORBIT -> ring(Math.min(6, n), r, 1.2, tick * 0.3);
            case HEART -> heart(n, r, rot);
            case STAR -> star(n, r, rot);
            case SPIRAL -> spiral(n, r, rot);
            case HELIX -> helix(n, r, rot, 1);
            case DOUBLE_HELIX -> helix(n, r, rot, 2);
            case VORTEX -> vortex(n, r, rot);
            case SPHERE -> sphere(n, r);
            case WINGS -> wings(n, r, rot);
            case PILLAR -> pillar(n);
            case ATOM -> atom(n, r, rot);
            case CUBE -> cube(n, r, rot);
            case FLOWER -> flower(n, r, rot);
            case INFINITY -> infinity(n, r, rot);
            case CROWN -> crown(n, r, rot);
            case SNOWFLAKE -> snowflake(n, r, rot);
            case GALAXY -> galaxy(n, r, rot);
            case TORUS -> torus(n, r, rot);
            case WAVE -> wave(n, r, rot);
            case CRESCENT -> crescent(n, r, rot);
            default -> ring(n, r, 1.0, rot);
        };
    }

    private static double[][] ring(int n, double r, double y, double rot) {
        double[][] pts = new double[n][3];
        for (int i = 0; i < n; i++) {
            double a = rot + i * (TWO_PI / n);
            pts[i] = new double[] {r * Math.cos(a), y, r * Math.sin(a)};
        }
        return pts;
    }

    private static double[][] heart(int n, double r, double rot) {
        double[][] pts = new double[n][3];
        double scale = r / 17.0;
        for (int i = 0; i < n; i++) {
            double t = i * (TWO_PI / n);
            double px = 16 * Math.pow(Math.sin(t), 3);
            double py = 13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t);
            double lx = px * scale;
            double ly = py * scale + 1.2;
            pts[i] = new double[] {lx * Math.cos(rot), ly, lx * Math.sin(rot)};
        }
        return pts;
    }

    private static double[][] star(int n, double r, double rot) {
        double[][] pts = new double[n][3];
        for (int i = 0; i < n; i++) {
            double frac = (double) i / n;
            double a = frac * 5 * TWO_PI;
            double rr = r * (0.5 + 0.5 * Math.cos(a));
            double lx = rr * Math.cos(frac * TWO_PI);
            double ly = rr * Math.sin(frac * TWO_PI) + 1.3;
            pts[i] = new double[] {lx * Math.cos(rot), ly, lx * Math.sin(rot)};
        }
        return pts;
    }

    private static double[][] spiral(int n, double r, double rot) {
        double[][] pts = new double[n][3];
        for (int i = 0; i < n; i++) {
            double frac = (double) i / n;
            double a = rot + frac * 4 * TWO_PI;
            double rr = r * frac;
            pts[i] = new double[] {rr * Math.cos(a), 0.6, rr * Math.sin(a)};
        }
        return pts;
    }

    private static double[][] helix(int n, double r, double rot, int strands) {
        double[][] pts = new double[n][3];
        double height = 2.0;
        for (int i = 0; i < n; i++) {
            double frac = (double) i / n;
            int strand = i % strands;
            double a = rot + frac * 3 * TWO_PI + strand * Math.PI;
            pts[i] = new double[] {r * Math.cos(a), frac * height, r * Math.sin(a)};
        }
        return pts;
    }

    private static double[][] vortex(int n, double r, double rot) {
        double[][] pts = new double[n][3];
        double height = 2.2;
        for (int i = 0; i < n; i++) {
            double frac = (double) i / n;
            double a = rot + frac * 5 * TWO_PI;
            double rr = r * frac;
            pts[i] = new double[] {rr * Math.cos(a), frac * height, rr * Math.sin(a)};
        }
        return pts;
    }

    private static double[][] sphere(int n, double r) {
        double[][] pts = new double[n][3];
        double golden = Math.PI * (3 - Math.sqrt(5));
        for (int i = 0; i < n; i++) {
            double y = 1 - (i / (double) Math.max(1, n - 1)) * 2;
            double rad = Math.sqrt(Math.max(0, 1 - y * y));
            double theta = golden * i;
            pts[i] = new double[] {r * Math.cos(theta) * rad, 1.2 + r * y, r * Math.sin(theta) * rad};
        }
        return pts;
    }

    private static double[][] wings(int n, double r, double rot) {
        double[][] pts = new double[n][3];
        double flap = 0.4 * Math.sin(rot * 2);
        for (int i = 0; i < n; i++) {
            int side = (i % 2 == 0) ? 1 : -1;
            double frac = (double) (i / 2) / Math.max(1, n / 2);
            double a = frac * (Math.PI * 0.8);
            double lx = side * (Math.sin(a) * r + 0.2);
            double ly = 1.6 + Math.cos(a) * r * 0.6 + flap * frac;
            double lz = -Math.cos(a) * r * 0.4 - 0.2;
            pts[i] = new double[] {lx, ly, lz};
        }
        return pts;
    }

    private static double[][] pillar(int n) {
        double[][] pts = new double[n][3];
        double height = 2.2;
        for (int i = 0; i < n; i++) {
            pts[i] = new double[] {0, (i / (double) Math.max(1, n - 1)) * height, 0};
        }
        return pts;
    }

    private static double[][] atom(int n, double r, double rot) {
        double[][] pts = new double[n][3];
        int rings = 3;
        int perRing = Math.max(1, n / rings);
        double lean = Math.toRadians(70);
        for (int i = 0; i < n; i++) {
            int ring = i % rings;
            double a = rot * 1.5 + (i / rings) * (TWO_PI / perRing);
            double bx = r * Math.cos(a);
            double by = r * Math.sin(a);
            double y1 = by * Math.cos(lean);
            double z1 = by * Math.sin(lean);
            double turn = ring * (Math.PI / rings);
            double x = bx * Math.cos(turn) - z1 * Math.sin(turn);
            double z = bx * Math.sin(turn) + z1 * Math.cos(turn);
            pts[i] = new double[] {x, 1.2 + y1, z};
        }
        return pts;
    }

    private static double[][] cube(int n, double r, double rot) {
        double h = r;
        double[][] corners = {
                {-h, -h, -h}, {h, -h, -h}, {h, -h, h}, {-h, -h, h},
                {-h, h, -h}, {h, h, -h}, {h, h, h}, {-h, h, h}
        };
        int[][] edges = {
                {0, 1}, {1, 2}, {2, 3}, {3, 0},
                {4, 5}, {5, 6}, {6, 7}, {7, 4},
                {0, 4}, {1, 5}, {2, 6}, {3, 7}
        };
        double[][] pts = new double[n][3];
        int per = Math.max(1, n / edges.length);
        for (int i = 0; i < n; i++) {
            int e = (i / per) % edges.length;
            double t = per <= 1 ? 0 : (double) (i % per) / per;
            double[] a = corners[edges[e][0]];
            double[] b = corners[edges[e][1]];
            double lx = a[0] + (b[0] - a[0]) * t;
            double ly = a[1] + (b[1] - a[1]) * t;
            double lz = a[2] + (b[2] - a[2]) * t;
            double x = lx * Math.cos(rot) - lz * Math.sin(rot);
            double z = lx * Math.sin(rot) + lz * Math.cos(rot);
            pts[i] = new double[] {x, 1.1 + ly, z};
        }
        return pts;
    }

    private static double[][] flower(int n, double r, double rot) {
        double[][] pts = new double[n][3];
        int petals = 4;
        for (int i = 0; i < n; i++) {
            double t = i * (TWO_PI / n);
            double rr = r * Math.cos(petals * t);
            double lx = rr * Math.cos(t);
            double lz = rr * Math.sin(t);
            double x = lx * Math.cos(rot) - lz * Math.sin(rot);
            double z = lx * Math.sin(rot) + lz * Math.cos(rot);
            pts[i] = new double[] {x, 0.6, z};
        }
        return pts;
    }

    private static double[][] infinity(int n, double r, double rot) {
        double[][] pts = new double[n][3];
        for (int i = 0; i < n; i++) {
            double t = i * (TWO_PI / n);
            double lx = r * Math.cos(t);
            double ly = r * 0.5 * Math.sin(2 * t);
            pts[i] = new double[] {lx * Math.cos(rot), 1.3 + ly, lx * Math.sin(rot)};
        }
        return pts;
    }

    private static double[][] crown(int n, double r, double rot) {
        double[][] pts = new double[n][3];
        double baseY = 2.2;
        for (int i = 0; i < n; i++) {
            double a = rot + i * (TWO_PI / n);
            double spike = (i % 2 == 0) ? 0.0 : 0.35;
            pts[i] = new double[] {r * Math.cos(a), baseY + spike, r * Math.sin(a)};
        }
        return pts;
    }

    private static double[][] snowflake(int n, double r, double rot) {
        double[][] pts = new double[n][3];
        int arms = 6;
        int per = Math.max(1, n / arms);
        for (int i = 0; i < n; i++) {
            int arm = i % arms;
            double frac = (double) (i / arms + 1) / per;
            double a = rot + arm * (TWO_PI / arms);
            double rr = r * frac;
            double lx = rr * Math.cos(a);
            double lz = rr * Math.sin(a);
            if ((i / arms) % 2 == 1 && frac < 0.9) {
                double twig = r * 0.18 * ((i % 2 == 0) ? 1 : -1);
                lx += twig * Math.cos(a + Math.PI / 2);
                lz += twig * Math.sin(a + Math.PI / 2);
            }
            pts[i] = new double[] {lx, 1.2, lz};
        }
        return pts;
    }

    private static double[][] galaxy(int n, double r, double rot) {
        double[][] pts = new double[n][3];
        int arms = 2;
        int per = Math.max(1, n / arms);
        for (int i = 0; i < n; i++) {
            int arm = i % arms;
            double frac = (double) (i / arms) / per;
            double a = rot + frac * 3 * TWO_PI + arm * Math.PI;
            double rr = r * frac;
            pts[i] = new double[] {rr * Math.cos(a), 0.6 + 0.1 * Math.sin(frac * 6), rr * Math.sin(a)};
        }
        return pts;
    }

    private static double[][] torus(int n, double r, double rot) {
        double[][] pts = new double[n][3];
        double tube = r * 0.35;
        double golden = Math.PI * (3 - Math.sqrt(5));
        for (int i = 0; i < n; i++) {
            double theta = rot + i * (TWO_PI / n) * 3;
            double u = i * golden;
            double ring = r + tube * Math.cos(u);
            pts[i] = new double[] {ring * Math.cos(theta), 1.2 + tube * Math.sin(u), ring * Math.sin(theta)};
        }
        return pts;
    }

    private static double[][] wave(int n, double r, double rot) {
        double[][] pts = new double[n][3];
        for (int i = 0; i < n; i++) {
            double a = i * (TWO_PI / n);
            double y = 1.2 + 0.35 * Math.sin(4 * a + rot * 2);
            pts[i] = new double[] {r * Math.cos(a), y, r * Math.sin(a)};
        }
        return pts;
    }

    private static double[][] crescent(int n, double r, double rot) {
        double[][] pts = new double[n][3];
        int half = Math.max(1, n / 2);
        double inset = r * 0.6;
        double shift = r * 0.5;
        for (int i = 0; i < n; i++) {
            double lx, ly;
            if (i < half) {
                double t = -Math.PI / 2 + (double) i / half * Math.PI;
                lx = r * Math.cos(t);
                ly = r * Math.sin(t);
            } else {
                double t = Math.PI / 2 - (double) (i - half) / half * Math.PI;
                lx = shift + inset * Math.cos(t);
                ly = inset * Math.sin(t);
            }
            pts[i] = new double[] {lx * Math.cos(rot), 1.3 + ly, lx * Math.sin(rot)};
        }
        return pts;
    }
}
