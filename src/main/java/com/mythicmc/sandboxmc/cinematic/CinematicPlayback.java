package com.mythicmc.sandboxmc.cinematic;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.event.instance.RemoveEntityFromInstanceEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.timer.Task;
import net.minestom.server.timer.TaskSchedule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Runs a camera path for one player, who spectates an invisible entity walked along the points.
 * The restore is the hard part: it is idempotent, the only way out, and driven from every exit
 * (path end, stop, sneak, instance change, disconnect, shutdown) so no player is stranded in spectator.
 */
public final class CinematicPlayback {

    private static final Logger LOGGER = LoggerFactory.getLogger(CinematicPlayback.class);

    private static final long MS_PER_TICK = 50;

    private static final double SYNC_DISTANCE = 8;

    private static final Map<UUID, Session> ACTIVE = new ConcurrentHashMap<>();

    private CinematicPlayback() {
    }

    /** Start {@code points} for {@code player}; a player already in a cinematic is restored first. */
    public static void start(Player player, List<CinematicPoint> points) {
        if (player == null || points == null || points.isEmpty()) {
            return;
        }
        Instance instance = player.getInstance();
        if (instance == null) {
            return;
        }
        stop(player);
        if (player.getInstance() != instance) return;
        Session session = new Session(player, instance, List.copyOf(points));
        ACTIVE.put(player.getUuid(), session);
        session.begin();
    }

    /** The boundary snapshots before removal events, so it must not bank temporary spectator mode. */
    public static GameMode modeOutsidePlayback(Player player) {
        Session session = ACTIVE.get(player.getUuid());
        return session != null && session.instance == player.getInstance() && !session.done.get()
                ? session.previousMode : player.getGameMode();
    }

    /** True while the player is held at a camera point, so their position is not their own. */
    public static boolean isPlaying(Player player) {
        Session session = ACTIVE.get(player.getUuid());
        return session != null && session.instance == player.getInstance() && !session.done.get();
    }

    public static void stop(Player player) {
        if (player == null) {
            return;
        }
        Session session = ACTIVE.get(player.getUuid());
        if (session != null) {
            session.finish(player);
        }
    }

    /** End every running cinematic on shutdown, so no one is saved in spectator at the camera's position. */
    public static void stopAll() {
        if (ACTIVE.isEmpty()) {
            return;
        }
        LOGGER.info("Ending {} running cinematic(s)...", ACTIVE.size());
        for (Session session : List.copyOf(ACTIVE.values())) {
            session.finish(MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(session.player));
        }
    }

    /** Disconnect restores while the player object is still valid, so the persisted state is the restored one. */
    public static void register(GlobalEventHandler events) {
        events.addListener(RemoveEntityFromInstanceEvent.class, event -> {
            if (event.getEntity() instanceof Player player) {
                Session session = ACTIVE.get(player.getUuid());
                if (session != null && session.instance == event.getInstance()) {
                    session.finish(player, false);
                }
            }
        });
        events.addListener(PlayerDisconnectEvent.class, event -> stop(event.getPlayer()));
    }

    private static final class Session {

        private final UUID player;
        private final Instance instance;
        private final List<CinematicPoint> points;
        private final GameMode previousMode;
        private final Pos previousPos;
        private final AtomicBoolean done = new AtomicBoolean();

        private Entity camera;
        private Task task;
        private long elapsedMs;
        private Pos lastSync;

        private Session(Player player, Instance instance, List<CinematicPoint> points) {
            this.player = player.getUuid();
            this.instance = instance;
            this.points = points;
            this.previousMode = player.getGameMode();
            this.previousPos = player.getPosition();
        }

        private synchronized void begin() {
            if (done.get()) return;
            Player p = online();
            if (p == null || p.getInstance() != instance) {
                finish(p);
                return;
            }
            Pos start = points.getFirst().pos();
            camera = new Entity(EntityType.ARMOR_STAND);
            camera.setInvisible(true);
            camera.setNoGravity(true);
            // Sink by eye height: the client renders a spectated entity from its eyes.
            camera.setInstance(instance, cameraPos(start));
            p.setGameMode(GameMode.SPECTATOR);
            p.spectate(camera);
            apply(p, start);
            task = MinecraftServer.getSchedulerManager()
                    .buildTask(this::tick)
                    .repeat(TaskSchedule.tick(1))
                    .schedule();
        }

        private synchronized void tick() {
            Player p = online();
            if (p == null || done.get()) {
                finish(p);
                return;
            }
            if (p.getInstance() != instance) {
                finish(p);
                return;
            }
            if (p.isSneaking()) {
                finish(p);
                return;
            }
            elapsedMs += MS_PER_TICK;
            Pos pose = poseAt(elapsedMs);
            if (pose == null) {
                finish(p);
                return;
            }
            apply(p, pose);
        }

        private Pos poseAt(long millis) {
            if (points.size() == 1) {
                return millis >= points.getFirst().travelMs() ? null : points.getFirst().pos();
            }
            long acc = 0;
            for (int i = 0; i < points.size() - 1; i++) {
                CinematicPoint from = points.get(i);
                long leg = from.travelMs();
                if (leg <= 0) {
                    continue;
                }
                if (millis < acc + leg) {
                    return from.interpolate(points.get(i + 1), (double) (millis - acc) / leg);
                }
                acc += leg;
            }
            return null;
        }

        /**
         * Moves the camera; the player is re-synced only once it is {@link #SYNC_DISTANCE} blocks away, enough to keep
         * chunks loaded without a position packet per tick.
         */
        private void apply(Player p, Pos pose) {
            if (camera != null && !camera.isRemoved()) {
                camera.teleport(cameraPos(pose));
                camera.setView(pose.yaw(), pose.pitch());
            }
            if (lastSync == null || lastSync.distanceSquared(pose) > SYNC_DISTANCE * SYNC_DISTANCE) {
                p.teleport(pose);
                lastSync = pose;
            }
        }

        private Pos cameraPos(Pos pose) {
            double eye = camera == null ? 0 : camera.getEyeHeight();
            return pose.withY(pose.y() - eye);
        }

        /** Puts the player back. Idempotent: every exit funnels here, so racing exits cannot restore twice. */
        private void finish(Player p) {
            finish(p, true);
        }

        private synchronized void finish(Player p, boolean restorePosition) {
            if (!done.compareAndSet(false, true)) {
                return;
            }
            boolean current = ACTIVE.remove(player, this);
            if (task != null) {
                task.cancel();
            }
            if (p != null && current) {
                // Stop spectating BEFORE removing the camera so the client never watches a missing entity.
                p.stopSpectating();
                if (p.getInstance() == instance) {
                    p.setGameMode(previousMode);
                    if (restorePosition) p.teleport(previousPos);
                }
            }
            if (camera != null && !camera.isRemoved()) {
                camera.remove();
            }
        }

        private Player online() {
            return MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(player);
        }
    }
}
