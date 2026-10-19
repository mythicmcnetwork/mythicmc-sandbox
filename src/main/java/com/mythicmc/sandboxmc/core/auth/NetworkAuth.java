package com.mythicmc.sandboxmc.core.auth;

import net.minestom.server.Auth;
import net.minestom.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The one place the server decides how players are authenticated, and inits the server
 * with that decision. This is the Mojang-side auth: it picks between trusting a Velocity proxy's
 * already-authenticated login, authenticating with Mojang directly, or skipping auth entirely for
 * local dev.
 *
 * <p>Three modes, resolved from the environment by {@link #init()}:</p>
 * <ul>
 *   <li>{@link Mode#VELOCITY}: behind a Velocity proxy. The proxy did the Mojang
 *       session-server handshake and forwards the player's real UUID and skin over the shared
 *       forwarding secret; this server trusts that and rejects any direct (non-proxy) connection.</li>
 *   <li>{@link Mode#ONLINE}: a standalone server with no proxy that authenticates each join against
 *       Mojang itself (real UUID and skin, encrypted). For a box exposed directly to players.</li>
 *   <li>{@link Mode#OFFLINE}: no Mojang auth at all. Usernames get a stable name-derived UUID (see
 *       {@link Identity#offlineUuid}) and blank skins. Dev only, a local "press Play" without the
 *       proxy running. Never expose it to the internet, anyone can log in as anyone.</li>
 * </ul>
 *
 * <p>Precedence in {@link #init()}: {@code VELOCITY_SECRET} set wins (you are behind the proxy and
 * must not also online-mode, that would double-authenticate and fail every join); else
 * {@code ONLINE_MODE=true} gives online mode; else offline, but only when asked for by
 * {@code ENV=LOCAL} or by {@code ONLINE_MODE=false} plus {@code ALLOW_OFFLINE=true}. Anything else
 * fails startup: a missing secret used to boot OFFLINE, and anyone reaching the port joined as any
 * name. Keys are read from a system property first, then
 * the environment.</p>
 *
 * <pre>{@code
 * public static void main(String[] args) {
 *     MinecraftServer server = NetworkAuth.init().server();
 *     Menus.register();
 *     // ... wire the rest, then:
 *     server.start("0.0.0.0", 25565);
 * }
 * }</pre>
 */
public final class NetworkAuth {

    private static final Logger LOGGER = LoggerFactory.getLogger(NetworkAuth.class);

    /** The Velocity modern-forwarding secret; must match the proxy's {@code forwarding.secret}. */
    public static final String VELOCITY_SECRET = "VELOCITY_SECRET";

    /** Set {@code true} to run a standalone online-mode server (ignored when a Velocity secret is set). */
    public static final String ONLINE_MODE = "ONLINE_MODE";

    /** With {@code ONLINE_MODE=false}, set {@code true} to boot OFFLINE outside {@code ENV=LOCAL}. */
    public static final String ALLOW_OFFLINE = "ALLOW_OFFLINE";

    /** The run environment; {@code LOCAL} is a developer's own machine and may boot OFFLINE. */
    public static final String ENV = "ENV";

    /** How players reaching this server are authenticated. */
    public enum Mode {
        /** Trust a Velocity proxy's forwarded, already-authenticated login (real Mojang UUID + skin). */
        VELOCITY,
        /** Authenticate each join against Mojang directly (real UUID + skin, no proxy). */
        ONLINE,
        /** No Mojang auth: name-derived UUIDs and blank skins. Dev only. */
        OFFLINE
    }

    /** The initialized server and the mode it was brought up in. */
    public record Result(MinecraftServer server, Mode mode) {

        /** Whether players carry a real, Mojang-authenticated identity (VELOCITY or ONLINE). */
        public boolean authenticated() {
            return mode != Mode.OFFLINE;
        }
    }

    private NetworkAuth() {
    }

    /**
     * Resolve the auth mode from the environment and init the server accordingly. See the class
     * doc for precedence. Call this once, it wraps {@link MinecraftServer#init}, which itself may
     * only be called once per JVM.
     */
    public static Result init() {
        return init(resolve(), env(VELOCITY_SECRET));
    }

    /** The mode {@link #init()} picks from the environment; throws when none was asked for. */
    static Mode resolve() {
        String secret = env(VELOCITY_SECRET);
        if (secret != null && !secret.isBlank()) {
            return Mode.VELOCITY;
        }
        String online = env(ONLINE_MODE);
        if (Boolean.parseBoolean(online)) {
            return Mode.ONLINE;
        }
        boolean local = "LOCAL".equalsIgnoreCase(env(ENV));
        boolean allowed = "false".equalsIgnoreCase(online) && Boolean.parseBoolean(env(ALLOW_OFFLINE));
        if (local || allowed) {
            return Mode.OFFLINE;
        }
        throw new IllegalStateException("Auth: no " + VELOCITY_SECRET + " and no " + ONLINE_MODE
                + "=true, refusing to boot OFFLINE where anyone can join as any name. Behind a Velocity proxy set "
                + VELOCITY_SECRET + "; a standalone box sets " + ONLINE_MODE + "=true; local dev sets "
                + ENV + "=LOCAL, or " + ONLINE_MODE + "=false with " + ALLOW_OFFLINE + "=true. "
                + "(" + ENV + "=" + env(ENV) + ", " + ONLINE_MODE + "=" + online + ")");
    }

    /**
     * Init the server in an explicit mode, bypassing the environment. {@code velocitySecret} is
     * required for {@link Mode#VELOCITY} and ignored otherwise. Useful for a test harness that
     * always wants offline, or a launcher that resolves config its own way.
     */
    public static Result init(Mode mode, String velocitySecret) {
        MinecraftServer server = switch (mode) {
            case VELOCITY -> {
                if (velocitySecret == null || velocitySecret.isBlank()) {
                    throw new IllegalArgumentException(
                            "VELOCITY mode needs a forwarding secret (set " + VELOCITY_SECRET + ").");
                }
                yield MinecraftServer.init(new Auth.Velocity(velocitySecret));
            }
            case ONLINE -> MinecraftServer.init(new Auth.Online());
            case OFFLINE -> MinecraftServer.init(new Auth.Offline());
        };
        log(mode);
        return new Result(server, mode);
    }

    private static void log(Mode mode) {
        switch (mode) {
            case VELOCITY -> LOGGER.info("Auth: Velocity modern forwarding on. Real Mojang UUID and "
                    + "skin come from the proxy; direct connections are rejected, join through the proxy.");
            case ONLINE -> LOGGER.info("Auth: online mode. This server authenticates each join with "
                    + "Mojang directly (real UUID and skin, no proxy).");
            case OFFLINE -> LOGGER.warn("Auth: OFFLINE mode, no Mojang authentication. Name-derived "
                    + "UUIDs and blank skins. Dev only, never expose this to the internet.");
        }
    }

    /** System property first (so {@code -DVELOCITY_SECRET=...} works), then the environment variable. */
    private static String env(String key) {
        String property = System.getProperty(key);
        return property != null ? property : System.getenv(key);
    }
}
