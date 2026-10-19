package com.mythicmc.sandboxmc.session;

import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.EquipmentSlot;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.event.player.PlayerStartFlyingWithElytraEvent;
import net.minestom.server.event.player.PlayerStopFlyingWithElytraEvent;
import net.minestom.server.item.Material;
import net.minestom.server.timer.TaskSchedule;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Minestom never checks an elytra is worn and never suspends the fly ability while gliding, so jump
 * ascends mid-glide (Bedrock-like) and removing the elytra keeps you gliding. This suspends flight for
 * the glide and ends a glide with no elytra. Flight is restored from the tracked set (not recomputed),
 * so it works in shared worlds too.
 */
public final class ElytraGuard {

    // Players whose fly ability we turned off for a glide, to restore on stop.
    private static final Set<UUID> suspendedFlight = ConcurrentHashMap.newKeySet();

    private ElytraGuard() {
    }

    public static void register() {
        GlobalEventHandler events = MinecraftServer.getGlobalEventHandler();

        events.addListener(PlayerStartFlyingWithElytraEvent.class, event -> {
            Player player = event.getPlayer();
            // No elytra worn: a client desync, or the chestplate was swapped.
            if (!hasElytra(player)) {
                player.setFlyingWithElytra(false);
                return;
            }
            if (player.isAllowFlying()) {
                suspendedFlight.add(player.getUuid());
                player.setFlying(false);
                player.setAllowFlying(false);
            }
        });

        events.addListener(PlayerStopFlyingWithElytraEvent.class, event -> restoreFlight(event.getPlayer()));

        // A disconnect mid-glide is cleaned up here; GameRuleService re-applies flight on the next
        // house entry.
        events.addListener(PlayerDisconnectEvent.class, event -> suspendedFlight.remove(event.getPlayer().getUuid()));

        // The server-side stop does not fire PlayerStopFlyingWithElytraEvent, so restore flight
        // directly. The equipment read only runs for gliding players.
        MinecraftServer.getSchedulerManager().buildTask(() -> {
            for (Player player : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                if (player.isFlyingWithElytra() && !hasElytra(player)) {
                    player.setFlyingWithElytra(false);
                    restoreFlight(player);
                }
            }
        }).repeat(TaskSchedule.tick(2)).schedule();
    }

    private static void restoreFlight(Player player) {
        if (suspendedFlight.remove(player.getUuid())) {
            player.setAllowFlying(true);
        }
    }

    private static boolean hasElytra(Player player) {
        return player.getEquipment(EquipmentSlot.CHESTPLATE).material() == Material.ELYTRA;
    }
}
