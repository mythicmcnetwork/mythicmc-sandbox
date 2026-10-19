package com.mythicmc.sandboxmc.session;

import com.mythicmc.sandboxmc.core.config.Env;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.event.player.PlayerGameModeChangeEvent;
import net.minestom.server.event.player.PlayerSpawnEvent;
import net.minestom.server.timer.TaskSchedule;

/**
 * Holds flight speed at vanilla: faster flight pulls chunks through generation faster on one shared
 * tick. It re-asserts on a timer because a client-side flight mod never changes the server's value, so
 * comparing getFlyingSpeed() sees nothing wrong; setFlyingSpeed always sends the abilities packet (the
 * first version guarded on getFlyingSpeed() > cap and did nothing). Clients lying about position are
 * the anticheat's job. MAX_FLY_SPEED_PERCENT (default 100) scales the cap; FLY_SPEED_REASSERT_TICKS
 * (default 20) sets the re-send interval.
 */
public final class FlightSpeedGuard {

    /** The cap is this unless a server deliberately raises it. */
    public static final float VANILLA_FLY_SPEED = 0.05f;

    private static boolean registered = false;
    private static volatile float cap = VANILLA_FLY_SPEED;

    private FlightSpeedGuard() {
    }

    public static void register() {
        if (registered) return;
        registered = true;

        cap = Env.getInt("MAX_FLY_SPEED_PERCENT", 100) / 100f * VANILLA_FLY_SPEED;
        int reassertTicks = Math.max(1, Env.getInt("FLY_SPEED_REASSERT_TICKS", 20));
        var events = MinecraftServer.getGlobalEventHandler();

        events.addListener(PlayerSpawnEvent.class, event -> apply(event.getPlayer()));
        // A gamemode change rewrites the ability flags; next tick, because the new abilities packet is
        // not built yet.
        events.addListener(PlayerGameModeChangeEvent.class, event -> {
            Player player = event.getPlayer();
            MinecraftServer.getSchedulerManager().buildTask(() -> apply(player))
                    .delay(TaskSchedule.nextTick())
                    .schedule();
        });

        // Keep putting the real speed back. Only for flying players.
        MinecraftServer.getSchedulerManager().buildTask(() -> {
            for (Player player : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                if (player.isFlying()) {
                    apply(player);
                }
            }
        }).repeat(TaskSchedule.tick(reassertTicks)).schedule();
    }

    /**
     * Unconditional on purpose: comparing against getFlyingSpeed() reads a value a client override
     * never touches.
     */
    public static void apply(Player player) {
        if (player != null) {
            player.setFlyingSpeed(cap);
        }
    }

    public static float cap() {
        return cap;
    }
}
