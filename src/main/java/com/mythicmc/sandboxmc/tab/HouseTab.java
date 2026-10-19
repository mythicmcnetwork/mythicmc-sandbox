package com.mythicmc.sandboxmc.tab;

import com.mythicmc.sandboxmc.session.Vanish;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.instance.AddEntityToInstanceEvent;
import net.minestom.server.network.packet.server.play.PlayerInfoUpdatePacket;

import java.util.List;

/**
 * Per-house tab list: trims each player's tab to the players in the same house instance (Minestom adds everyone globally).
 * It flips the {@code listed} flag per viewer with an {@link PlayerInfoUpdatePacket.Action#UPDATE_LISTED} packet rather than removing entries, which would forget skins. The same mechanism hides {@link Vanish vanished} players.
 * Minestom auto-adds everyone {@code listed=true}; {@link #recompute(Player)} corrects rows right after (at most a one-tick flicker on join). It runs on {@link AddEntityToInstanceEvent} and is also called by {@link Vanish}.
 */
public final class HouseTab {

    private HouseTab() {
    }

    public static void register(GlobalEventHandler events) {
        events.addListener(AddEntityToInstanceEvent.class, event -> {
            if (event.getEntity() instanceof Player player) {
                // Next tick: let the instance assignment and Minestom's own add packets settle first.
                player.scheduler().scheduleNextTick(() -> {
                    if (player.isOnline()) {
                        recompute(player);
                    }
                });
            }
        });
    }

    public static void recompute(Player player) {
        for (Player other : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
            if (other == player) {
                continue;
            }
            setListed(player, other, visible(player, other));
            setListed(other, player, visible(other, player));
        }
    }

    private static boolean visible(Player viewer, Player target) {
        if (viewer == target) {
            return true;
        }
        if (viewer.getInstance() == null || viewer.getInstance() != target.getInstance()) {
            return false; // different house (or not spawned yet)
        }
        return !Vanish.isVanished(target.getUuid());
    }

    private static void setListed(Player viewer, Player target, boolean listed) {
        PlayerInfoUpdatePacket.Entry entry = new PlayerInfoUpdatePacket.Entry(
                target.getUuid(), target.getUsername(), List.of(), listed,
                0, GameMode.SURVIVAL, null, null, 0, false);
        viewer.sendPacket(new PlayerInfoUpdatePacket(PlayerInfoUpdatePacket.Action.UPDATE_LISTED, entry));
    }
}
