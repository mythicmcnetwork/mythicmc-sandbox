package com.mythicmc.sandboxmc.particle;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.network.packet.server.play.ParticlePacket;
import net.minestom.server.particle.Particle;
import net.minestom.server.timer.Task;
import net.minestom.server.timer.TaskSchedule;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.IntFunction;

/**
 * Turns a {@link ParticleSpec} into packets and sends them under each viewer's {@link ParticleBudget}. Stateless
 * apart from the budgets, so safe from any tick thread. {@code tick} animates rotating shapes (any rising value).
 * Geometric shapes are capped single particles at exact offsets; spread shapes are one packet the client scatters.
 */
public final class ParticleEmitter {

    private static final int MAX_POINTS = 48;
    private static final int PREVIEW_EMISSIONS = 30;
    private static final double TWO_PI = Math.PI * 2;
    private static final double GOLDEN = Math.PI * (3 - Math.sqrt(5));
    private static final Map<Player, ParticleBudget> BUDGETS = new WeakHashMap<>();

    private ParticleEmitter() {
    }

    public static void emit(Collection<? extends Player> viewers, Pos center, ParticleSpec spec, long tick) {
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

    /** Plays a snapshot of {@code spec} on the player for about three seconds with the inventory closed, then {@code after}. */
    static void preview(Player player, ParticleSpec spec, Runnable after) {
        ParticleSpec snapshot = spec.copy();
        player.closeInventory();
        Task[] holder = new Task[1];
        int[] counter = {0};
        holder[0] = MinecraftServer.getSchedulerManager().buildTask(() -> {
            if (!player.isOnline() || player.getInstance() == null) {
                holder[0].cancel();
            } else if (counter[0] >= PREVIEW_EMISSIONS) {
                holder[0].cancel();
                after.run();
            } else {
                emit(List.of(player), player.getPosition(), snapshot, counter[0]++);
            }
        }).repeat(TaskSchedule.tick(2)).schedule();
    }

    private static List<ParticlePacket> packets(Pos center, ParticleSpec spec, long tick) {
        Particle particle = spec.toParticle();
        ParticleShape shape = spec.shapeEnum();
        double cx = center.x(), cy = center.y(), cz = center.z();
        int count = Math.max(1, spec.count);
        float speed = (float) spec.speed;
        float r = (float) Math.max(0.1, spec.radius);
        return switch (shape.kind()) {
            case TRAIL -> List.of(new ParticlePacket(particle, cx, cy + 0.15, cz, 0.08f, 0.08f, 0.08f, speed, count));
            case SPREAD -> List.of(switch (shape) {
                case BURST -> new ParticlePacket(particle, cx, cy + 1.0, cz, r, r, r, Math.max(0.05f, speed), count);
                case FOUNTAIN -> new ParticlePacket(particle, cx, cy + 0.2, cz,
                        r * 0.3f, 0.01f, r * 0.3f, Math.max(0.2f, speed), count);
                default -> new ParticlePacket(particle, cx, cy + 1.0, cz, 0.05f, 0.05f, 0.05f, speed, count);
            });
            case GEOMETRIC -> {
                List<ParticlePacket> out = new ArrayList<>();
                for (double[] p : geometry(shape, spec, tick)) {
                    out.add(new ParticlePacket(particle, cx + p[0], cy + p[1], cz + p[2], 0f, 0f, 0f, 0f, 1));
                }
                yield out;
            }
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
            case HEART -> points(n, i -> {
                double t = i * (TWO_PI / n);
                double scale = r / 17.0;
                double px = 16 * Math.pow(Math.sin(t), 3);
                double py = 13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t);
                return facing(px * scale, py * scale + 1.2, rot);
            });
            case STAR -> points(n, i -> {
                double frac = (double) i / n;
                double rr = r * (0.5 + 0.5 * Math.cos(frac * 5 * TWO_PI));
                return facing(rr * Math.cos(frac * TWO_PI), rr * Math.sin(frac * TWO_PI) + 1.3, rot);
            });
            case SPIRAL -> points(n, i -> polar(r * i / n, rot + (double) i / n * 4 * TWO_PI, 0.6));
            case HELIX -> helix(n, r, rot, 1);
            case DOUBLE_HELIX -> helix(n, r, rot, 2);
            case VORTEX -> points(n, i -> {
                double frac = (double) i / n;
                return polar(r * frac, rot + frac * 5 * TWO_PI, frac * 2.2);
            });
            case SPHERE -> points(n, i -> {
                double y = 1 - (i / (double) Math.max(1, n - 1)) * 2;
                return polar(r * Math.sqrt(Math.max(0, 1 - y * y)), GOLDEN * i, 1.2 + r * y);
            });
            case WINGS -> points(n, i -> {
                int side = i % 2 == 0 ? 1 : -1;
                double frac = (double) (i / 2) / Math.max(1, n / 2);
                double a = frac * (Math.PI * 0.8);
                double flap = 0.4 * Math.sin(rot * 2);
                return new double[] {side * (Math.sin(a) * r + 0.2), 1.6 + Math.cos(a) * r * 0.6 + flap * frac,
                        -Math.cos(a) * r * 0.4 - 0.2};
            });
            case PILLAR -> points(n, i -> new double[] {0, (i / (double) Math.max(1, n - 1)) * 2.2, 0});
            case ATOM -> atom(n, r, rot);
            case CUBE -> cube(n, r, rot);
            case FLOWER -> points(n, i -> {
                double t = i * (TWO_PI / n);
                double rr = r * Math.cos(4 * t);
                return spun(rr * Math.cos(t), 0.6, rr * Math.sin(t), rot);
            });
            case INFINITY -> points(n, i -> {
                double t = i * (TWO_PI / n);
                return facing(r * Math.cos(t), 1.3 + r * 0.5 * Math.sin(2 * t), rot);
            });
            case CROWN -> points(n, i -> polar(r, rot + i * (TWO_PI / n), 2.2 + (i % 2 == 0 ? 0.0 : 0.35)));
            case SNOWFLAKE -> snowflake(n, r, rot);
            case GALAXY -> points(n, i -> {
                double frac = (double) (i / 2) / Math.max(1, n / 2);
                return polar(r * frac, rot + frac * 3 * TWO_PI + (i % 2) * Math.PI, 0.6 + 0.1 * Math.sin(frac * 6));
            });
            case TORUS -> points(n, i -> {
                double tube = r * 0.35;
                double u = i * GOLDEN;
                return polar(r + tube * Math.cos(u), rot + i * (TWO_PI / n) * 3, 1.2 + tube * Math.sin(u));
            });
            case WAVE -> points(n, i -> {
                double a = i * (TWO_PI / n);
                return polar(r, a, 1.2 + 0.35 * Math.sin(4 * a + rot * 2));
            });
            case CRESCENT -> crescent(n, r, rot);
            default -> ring(n, r, 1.0, rot);
        };
    }

    private static double[][] points(int n, IntFunction<double[]> at) {
        double[][] pts = new double[n][];
        for (int i = 0; i < n; i++) {
            pts[i] = at.apply(i);
        }
        return pts;
    }

    private static double[] polar(double radius, double angle, double y) {
        return new double[] {radius * Math.cos(angle), y, radius * Math.sin(angle)};
    }

    /** A point of an upright planar shape, the plane turned {@code rot} about the vertical axis. */
    private static double[] facing(double lx, double ly, double rot) {
        return new double[] {lx * Math.cos(rot), ly, lx * Math.sin(rot)};
    }

    /** A horizontal-plane point spun {@code rot} about the vertical axis. */
    private static double[] spun(double lx, double y, double lz, double rot) {
        return new double[] {lx * Math.cos(rot) - lz * Math.sin(rot), y, lx * Math.sin(rot) + lz * Math.cos(rot)};
    }

    private static double[][] ring(int n, double r, double y, double rot) {
        return points(n, i -> polar(r, rot + i * (TWO_PI / n), y));
    }

    private static double[][] helix(int n, double r, double rot, int strands) {
        return points(n, i -> {
            double frac = (double) i / n;
            return polar(r, rot + frac * 3 * TWO_PI + (i % strands) * Math.PI, frac * 2.0);
        });
    }

    private static double[][] atom(int n, double r, double rot) {
        int rings = 3;
        int perRing = Math.max(1, n / rings);
        double lean = Math.toRadians(70);
        return points(n, i -> {
            double a = rot * 1.5 + (i / rings) * (TWO_PI / perRing);
            double by = r * Math.sin(a);
            return spun(r * Math.cos(a), 1.2 + by * Math.cos(lean), by * Math.sin(lean), (i % rings) * (Math.PI / rings));
        });
    }

    private static final int[][] CUBE_EDGES = {
            {0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};

    private static double[][] cube(int n, double h, double rot) {
        double[][] corners = {{-h, -h, -h}, {h, -h, -h}, {h, -h, h}, {-h, -h, h},
                {-h, h, -h}, {h, h, -h}, {h, h, h}, {-h, h, h}};
        int per = Math.max(1, n / CUBE_EDGES.length);
        return points(n, i -> {
            int[] edge = CUBE_EDGES[(i / per) % CUBE_EDGES.length];
            double t = per <= 1 ? 0 : (double) (i % per) / per;
            double[] a = corners[edge[0]];
            double[] b = corners[edge[1]];
            return spun(a[0] + (b[0] - a[0]) * t, 1.1 + a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t, rot);
        });
    }

    private static double[][] snowflake(int n, double r, double rot) {
        int arms = 6;
        int per = Math.max(1, n / arms);
        return points(n, i -> {
            double frac = (double) (i / arms + 1) / per;
            double a = rot + (i % arms) * (TWO_PI / arms);
            double lx = r * frac * Math.cos(a);
            double lz = r * frac * Math.sin(a);
            if ((i / arms) % 2 == 1 && frac < 0.9) {
                double twig = r * 0.18 * (i % 2 == 0 ? 1 : -1);
                lx += twig * Math.cos(a + Math.PI / 2);
                lz += twig * Math.sin(a + Math.PI / 2);
            }
            return new double[] {lx, 1.2, lz};
        });
    }

    private static double[][] crescent(int n, double r, double rot) {
        int half = Math.max(1, n / 2);
        return points(n, i -> {
            if (i < half) {
                double t = -Math.PI / 2 + (double) i / half * Math.PI;
                return facing(r * Math.cos(t), 1.3 + r * Math.sin(t), rot);
            }
            double t = Math.PI / 2 - (double) (i - half) / half * Math.PI;
            return facing(r * 0.5 + r * 0.6 * Math.cos(t), 1.3 + r * 0.6 * Math.sin(t), rot);
        });
    }
}
