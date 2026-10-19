package com.mythicmc.sandboxmc.engine;

import net.minestom.server.item.Material;

import java.util.List;

public interface EngineType {

    String id();

    String displayName();

    Material icon();

    default List<ParamSpec> params() {
        return List.of();
    }
}
