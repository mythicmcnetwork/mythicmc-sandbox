package com.mythicmc.sandboxmc.engine;

import com.mythicmc.sandboxmc.house.House;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface CinematicService {

    void play(UUID player, House house, String name);

    void stop(UUID player);

    Collection<String> names(House house);

    static CinematicService noop() {
        return new CinematicService() {
            @Override public void play(UUID player, House house, String name) { }
            @Override public void stop(UUID player) { }
            @Override public Collection<String> names(House house) { return List.of(); }
        };
    }
}
