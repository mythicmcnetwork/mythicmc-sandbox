package com.mythicmc.sandboxmc.worldgen.gen;

import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.network.ConnectionState;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Minestom sends the biome registry once, during configuration, but BiomeFactory registers biomes lazily (a house's
 * regions are only read when it loads). A client whose registry predates a biome gets a chunk with an index past the
 * end of it and disconnects with "Network protocol error"; it only bites the first visitor into a house with
 * recoloured regions after a restart. Worlds.send consults isStale on every cross-world move and routes through
 * WorldEntry.routeTo to resend the registry. Snapshot at the end of each configuration, which is exactly when the
 * client receives it.
 */
public final class BiomeRegistrySync {

    private static final Map<UUID, Integer> seen = new ConcurrentHashMap<>();

    private BiomeRegistrySync() {
    }

    public static void register(GlobalEventHandler events) {
        events.addListener(PlayerDisconnectEvent.class, event -> seen.remove(event.getPlayer().getUuid()));
    }

    public static void snapshot(Player player) {
        seen.put(player.getUuid(), BiomeFactory.version());
    }

    /** No snapshot counts as stale: one reconfigure beats risking the kick. */
    public static boolean isStale(Player player) {
        Integer version = seen.get(player.getUuid());
        return version == null || version < BiomeFactory.version();
    }

    /** A player can only be bounced back to configuration from the play state. */
    public static boolean canReconfigure(Player player) {
        return player.getPlayerConnection().getServerState() == ConnectionState.PLAY;
    }

}
