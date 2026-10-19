package com.mythicmc.sandboxmc.boot;

import com.mythicmc.sandboxmc.core.config.Env;

/**
 * Must run before the first Minestom class loads: ServerFlag reads its properties once at class-init.
 * No Minestom imports here, so loading this class does not drag ServerFlag in.
 */
public final class BootFlags {

    private BootFlags() {
    }

    public static void applyAll() {
        // Minestom freezes the dynamic registries once started; worlds built at runtime register
        // dimensions/biomes.
        System.setProperty("minestom.registry.unsafe-ops", "true");

        // Local dev: load .env.local/.env so Play from the IDE picks up config. Real env vars and -D
        // still win.
        Env.loadDotenv(".env.local", ".env");

        // Smoothing for fresh-terrain joins: a full view-distance burst stalls the tick and the
        // connection drops. View distance 7 (from 8), chunk queue 16/tick (from 64), keep-alive
        // kick 30s (from 15s). applyFlag never overrides an explicit -Dminestom.*.
        applyFlag("minestom.chunk-view-distance", Env.get("CHUNK_VIEW_DISTANCE", "7"));
        applyFlag("minestom.chunk-queue.max-per-tick", Env.get("CHUNK_MAX_PER_TICK", "16"));
        applyFlag("minestom.keep-alive-kick", Env.get("KEEP_ALIVE_KICK_MS", "30000"));
    }

    private static void applyFlag(String property, String value) {
        if (System.getProperty(property) == null) {
            System.setProperty(property, value);
        }
    }
}
