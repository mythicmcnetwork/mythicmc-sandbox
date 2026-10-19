package com.mythicmc.sandboxmc.build.storage.world;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;

import java.util.UUID;

public record WorldOwnerStorage(
        UUID playerId
) {
    public boolean isOwner(BuildPlayer player) {
        return player != null && player.getUuid().equals(playerId);
    }

    public boolean isOwner(UUID accountId) {
        return playerId.equals(accountId);
    }
}
