package com.mythicmc.sandboxmc.core.gui;

/**
 * The kind of click a {@link Menu} handler receives, the port of Bukkit's ClickType down to
 * the cases a display menu actually cares about. {@link Menus} maps Minestom's {@code Click}
 * sealed types onto this so handler code stays free of the server API
 * ({@code t -> if (t.isRight()) ...}).
 */
public enum ClickType {

    LEFT,
    SHIFT_LEFT,
    RIGHT,
    SHIFT_RIGHT,
    MIDDLE,
    /** The synthetic "collect to cursor" double-click; {@link Menus} never dispatches it. */
    DOUBLE_CLICK,
    OTHER;

    public boolean isLeft() {
        return this == LEFT || this == SHIFT_LEFT;
    }

    public boolean isRight() {
        return this == RIGHT || this == SHIFT_RIGHT;
    }

    public boolean isShift() {
        return this == SHIFT_LEFT || this == SHIFT_RIGHT;
    }
}
