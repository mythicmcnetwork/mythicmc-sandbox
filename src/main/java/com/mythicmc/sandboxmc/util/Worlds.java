package com.mythicmc.sandboxmc.util;

import com.mythicmc.sandboxmc.build.mode.BuildMode;
import com.mythicmc.sandboxmc.house.storage.HouseChunkStreaming;
import com.mythicmc.sandboxmc.worldgen.WorldEntry;
import com.mythicmc.sandboxmc.worldgen.gen.BiomeRegistrySync;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;

/** Use for every world move: Minestom's setInstance throws when the target is the player's current instance. */
public final class Worlds {

    public static void send(Player player, Instance target, Pos spawn) {
        HouseChunkStreaming.hint(target, spawn, player.effectiveViewDistance() + 2);
        // Tear down build state while still in the old world, where its outlines and sidebar render.
        if (player.getInstance() != target) {
            BuildMode.leave(player);
            var houses = com.mythicmc.sandboxmc.SandboxServices.houses();
            var leaving = houses == null ? null : houses.byInstance(player.getInstance());
            if (leaving != null) {
                leaving.recordLeaving(player);
            }
        }
        // Bounce through configuration to resend the biome registry before any target chunk reaches the client.
        if (BiomeRegistrySync.isStale(player) && BiomeRegistrySync.canReconfigure(player)) {
            WorldEntry.routeTo(player, target, spawn);
            return;
        }
        if (player.getInstance() == target) {
            player.teleport(spawn);
        } else {
            player.setInstance(target, spawn);
        }
    }

    private Worlds() {
    }
}
