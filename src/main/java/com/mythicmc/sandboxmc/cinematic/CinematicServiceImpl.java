package com.mythicmc.sandboxmc.cinematic;

import com.mythicmc.sandboxmc.engine.CinematicService;
import com.mythicmc.sandboxmc.house.House;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public final class CinematicServiceImpl implements CinematicService {

    private final CinematicStore store;

    public CinematicServiceImpl(CinematicStore store) {
        this.store = store;
    }

    @Override
    public void play(UUID player, House house, String name) {
        if (player == null || house == null || name == null || name.isBlank()) {
            return;
        }
        List<CinematicPoint> points = store.get(house, name.trim());
        if (points == null || points.isEmpty()) {
            return;
        }
        Player target = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(player);
        if (target != null) {
            // Copy: the editor may mutate the stored list on the main thread while this one plays.
            CinematicPlayback.start(target, List.copyOf(points));
        }
    }

    @Override
    public void stop(UUID player) {
        if (player == null) {
            return;
        }
        Player target = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(player);
        if (target != null) {
            CinematicPlayback.stop(target);
        }
    }

    @Override
    public Collection<String> names(House house) {
        return store.names(house);
    }
}
