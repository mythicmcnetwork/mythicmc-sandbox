package com.mythicmc.sandboxmc.scoreboard;

import net.minestom.server.instance.Instance;

import java.util.List;

/**
 * Supplies the sidebar for a player in a shared world rather than a house. Lives in this package so {@code worldgen} can implement it without the board depending on world code.
 */
@FunctionalInterface
public interface WorldBoardSource {

    Info resolve(Instance instance);

    record Info(String title, List<String> lines) {
    }
}
