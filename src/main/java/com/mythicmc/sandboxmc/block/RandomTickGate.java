package com.mythicmc.sandboxmc.block;

import net.minestom.server.MinecraftServer;
import net.minestom.server.event.GlobalEventHandler;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Makes random-tick decay obey the Block Updates gamerule: the library's ungated "random-ticking" global node ignores
 * the per-plot freeze, and the shared random-tick speed can't be set per plot, so the node is replaced.
 */
public final class RandomTickGate {

    private RandomTickGate() {
    }

    public static void register() {
        GlobalEventHandler global = MinecraftServer.getGlobalEventHandler();
        global.removeChildren("random-ticking");
        global.addChild(SelectiveRandomTicks.node(() -> ThreadLocalRandom.current().nextLong()));
    }
}
