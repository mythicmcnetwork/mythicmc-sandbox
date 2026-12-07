package com.mythicmc.sandboxmc.engine;

public enum MatchMode {
    ALL,
    ANY;

    /** Reads a stored mode; anything but "ANY" is ALL. */
    public static MatchMode of(String raw) {
        return "ANY".equalsIgnoreCase(raw) ? ANY : ALL;
    }
}
