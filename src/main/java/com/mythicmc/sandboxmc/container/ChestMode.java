package com.mythicmc.sandboxmc.container;

/**
 * How a container behaves for non-owners, set in {@link ChestModeMenu}. Owners always get the mode menu. New containers start {@link #CLOSED}.
 */
public enum ChestMode {

    CLOSED,
    OPEN,
    /** Each opener gets a fresh copy, so taking never depletes the source. */
    REPLICATE;

    public static ChestMode fromName(String name) {
        if (name == null) {
            return CLOSED;
        }
        try {
            return ChestMode.valueOf(name);
        } catch (IllegalArgumentException e) {
            return CLOSED;
        }
    }
}
