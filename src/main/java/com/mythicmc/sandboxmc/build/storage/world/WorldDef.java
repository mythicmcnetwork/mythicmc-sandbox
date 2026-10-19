package com.mythicmc.sandboxmc.build.storage.world;

import java.util.UUID;

public record WorldDef(UUID id, WorldOwnerStorage ownership) {

    public String idHex() {
        return id.toString().replace("-", "");
    }

    @Override
    public String toString() {
        return "(" + idHex() + ")";
    }
}
