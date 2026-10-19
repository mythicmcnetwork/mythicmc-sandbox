package com.mythicmc.sandboxmc.build.jobs;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import net.minestom.server.entity.Player;

import java.util.UUID;

public record JobOwner(UUID uuid, String username) {
    public boolean is(Player player) {
        return uuid.equals(player.getUuid());
    }

    public boolean is(BuildPlayer player) {
        return uuid.equals(player.getUuid());
    }

    public static JobOwner fromPlayer(BuildPlayer player) {
        return new JobOwner(player.getUuid(), player.getUsername());
    }
}
