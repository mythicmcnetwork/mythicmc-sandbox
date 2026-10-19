package com.mythicmc.sandboxmc.engine;

import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.VisitorMode;

import java.util.UUID;

public interface RoleQuery {

    boolean isOwner(House house, UUID player);

    boolean canBuild(House house, UUID player);

    static RoleQuery ownerOnly() {
        return new RoleQuery() {
            @Override public boolean isOwner(House house, UUID player) {
                // A creator previewing as a visitor takes the guest path here too.
                return house != null && player != null && player.equals(house.owner())
                        && !VisitorMode.isActive(player);
            }
            @Override public boolean canBuild(House house, UUID player) {
                return isOwner(house, player);
            }
        };
    }
}
