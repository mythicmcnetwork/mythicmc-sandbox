package com.mythicmc.sandboxmc.core.gui;

import com.mythicmc.sandboxmc.core.text.CoreStrings;
import net.minestom.server.entity.Player;

/**
 * The last line of a tile: what a click does, or why it cannot be clicked. The apostrophe marks the
 * button ({@code 🖰'} right, {@code '🖰} left); two actions list right first in yellow, left second in
 * aqua. A state a player cannot act on is {@link #blocked}, never the action in a quieter colour: a
 * greyed offer reads as a button, gets clicked, and refuses. Colours and glyphs are written out rather
 * than tagged because {@code <cta>} means different things in Text and MiniText. The mouse and sneak
 * glyphs are resource-pack symbols. A null player reads English.
 */
public final class Cta {

    private static final String MOUSE = "🖰";
    private static final String SNEAK = "🚼";
    private static final String YELLOW = "<#FFE056>";
    private static final String BLUE = "<aqua>";

    private Cta() {
    }

    /** Either click. Glyph only: the pack draws the apostrophe as a mouse of its own. */
    public static String click(Player player, String action) {
        return YELLOW + MOUSE + " " + CoreStrings.text(player, "cta.click", "action", action);
    }

    public static String right(Player player, String action) {
        return YELLOW + MOUSE + "' " + CoreStrings.text(player, "cta.right", "action", action);
    }

    public static String left(Player player, String action) {
        return BLUE + "'" + MOUSE + " " + CoreStrings.text(player, "cta.left", "action", action);
    }

    public static String shift(Player player, String action) {
        return BLUE + SNEAK + MOUSE + " " + CoreStrings.text(player, "cta.shift", "action", action);
    }

    public static String click(String action) {
        return click(null, action);
    }

    public static String right(String action) {
        return right(null, action);
    }

    public static String left(String action) {
        return left(null, action);
    }

    /** What is in the way, as a short statement: "No keys for this cage!". */
    public static String blocked(String reason) {
        return "<red>✘ " + reason;
    }
}
