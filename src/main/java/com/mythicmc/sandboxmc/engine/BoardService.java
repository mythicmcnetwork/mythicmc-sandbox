package com.mythicmc.sandboxmc.engine;

import java.util.UUID;

/**
 * Lines are raw; colours and placeholders resolve per viewer on every draw. PLAYER is a personal layer
 * seeded from the SANDBOX board on first touch.
 */
public interface BoardService {

    enum Scope {
        PLAYER,
        SANDBOX;

        public static Scope of(String raw) {
            return raw != null && raw.trim().equalsIgnoreCase("sandbox") ? SANDBOX : PLAYER;
        }
    }

    void setTitle(UUID player, UUID instance, Scope scope, String title);

    /** line is 1-based; a gap pads with blanks and lines past the sidebar's 15 are dropped. */
    void setLine(UUID player, UUID instance, Scope scope, int line, String text);

    void removeLine(UUID player, UUID instance, Scope scope, int line);

    void clear(UUID player, UUID instance, Scope scope);

    void setVisible(UUID player, UUID instance, Scope scope, boolean visible);

    /**
     * A PLAYER reset returns the player to the sandbox board; a SANDBOX reset drops the shared board until
     * its board function runs again.
     */
    void reset(UUID player, UUID instance, Scope scope);

    static BoardService noop() {
        return new BoardService() {
            @Override public void setTitle(UUID player, UUID instance, Scope scope, String title) { }
            @Override public void setLine(UUID player, UUID instance, Scope scope, int line, String text) { }
            @Override public void removeLine(UUID player, UUID instance, Scope scope, int line) { }
            @Override public void clear(UUID player, UUID instance, Scope scope) { }
            @Override public void setVisible(UUID player, UUID instance, Scope scope, boolean visible) { }
            @Override public void reset(UUID player, UUID instance, Scope scope) { }
        };
    }
}
