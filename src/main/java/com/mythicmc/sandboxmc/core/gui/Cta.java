package com.mythicmc.sandboxmc.core.gui;

import com.mythicmc.sandboxmc.core.text.Words;

/**
 * The last line of a tile: what a click does, or why it cannot be clicked.
 *
 * <p>A click call to action is the mouse glyph, the
 * spelled-out interaction ("Right click", "Left click", "Shift Click", never just the glyph), then the
 * action. The apostrophe marks which button: {@code 🖰'} for right, {@code '🖰} for left, on the side
 * the click lands. Two actions on one tile list the right click first in cta yellow and the left click
 * second in aqua.</p>
 *
 * <p><b>{@link #blocked(String)} is the half that keeps a menu honest.</b> A state a player cannot act
 * on is never the action written in a quieter colour. A greyed out "Left click to buy, once you can
 * afford it" is a button lying about being a button: it reads as clickable, gets clicked, and refuses.
 * The blocked line replaces the offer outright with whatever is in the way, marked with a cross and
 * fully red, which is Kloon's {@code <!cta>} treatment and the shape every ported creative menu
 * already uses. The facts a player needs in order to clear the block (a price, a balance, a count)
 * belong on the rows above it, never inside the state line.</p>
 *
 * <p>Each method writes the colour and the glyph out rather than leaning on a tag, because the tree
 * has two MiniMessage vocabularies ({@link com.mythicmc.sandboxmc.core.text.Text} and this package's
 * {@code MiniText}) and {@code <cta>} does not mean the same thing in both: in one it only tints the
 * line, in the other it also injects the glyph. A line built here renders the same through either.</p>
 *
 * <p>The mouse and sneak glyphs are resource-pack symbols, so they draw as icons for players on the
 * pack and as small boxes otherwise.</p>
 */
public final class Cta {

    private static final String MOUSE = "🖰";
    private static final String SNEAK = "🚼"; // U+1F6BC, the pack's sneak glyph
    private static final String YELLOW = "<#FFE056>"; // first / primary action (the cta yellow)
    private static final String BLUE = "<aqua>";      // second action

    /**
     * Either-click action (fires on left or right), listed alone and yellow: {@code Click to select}.
     *
     * <p>Glyph only, no apostrophe. The apostrophe is the button marker for {@link #right}/{@link
     * #left} and the pack draws it as a mouse of its own, so a line carrying both shows two.</p>
     */
    public static String click(String action) {
        return YELLOW + MOUSE + " "
                + Words.text("core.cta.click", "Click to {action}", "action", action);
    }

    /** Right-click action, listed first and yellow: {@code 🖰' Right click to teleport}. */
    public static String right(String action) {
        return YELLOW + MOUSE + "' "
                + Words.text("core.cta.right", "Right click to {action}", "action", action);
    }

    /** Left-click action, listed second and blue: {@code '🖰 Left click to edit}. */
    public static String left(String action) {
        return BLUE + "'" + MOUSE + " "
                + Words.text("core.cta.left", "Left click to {action}", "action", action);
    }

    /** Shift-click action, blue, sneak glyph before the mouse: {@code 🚼🖰 Shift Click to confirm}. */
    public static String shift(String action) {
        return BLUE + SNEAK + MOUSE + " "
                + Words.text("core.cta.shift", "Shift Click to {action}", "action", action);
    }

    /**
     * What is in the way, in place of the action: {@code ✘ Not enough Essence!}
     *
     * <p>Keep it short and keep it a statement of the block, "No keys for this cage!", "Locked, buy
     * the one below it first!". Never a dimmed copy of the thing they cannot do, and never a promise
     * about later. Whatever a player needs in order to clear it goes on the rows above.</p>
     */
    public static String blocked(String reason) {
        return "<red>✘ " + reason;
    }

    /** Already done, so there is nothing to offer and nothing in the way either. */
    public static String done(String state) {
        return "<green>✔ " + state;
    }

    /** Player-aware variants for menus that render a tile for each viewer. */
    public static String click(net.minestom.server.entity.Player player, String action) {
        return YELLOW + MOUSE + " " + com.mythicmc.sandboxmc.core.text.CoreStrings.text(player, "cta.click", "action", action);
    }

    public static String right(net.minestom.server.entity.Player player, String action) {
        return YELLOW + MOUSE + "' " + com.mythicmc.sandboxmc.core.text.CoreStrings.text(player, "cta.right", "action", action);
    }

    public static String left(net.minestom.server.entity.Player player, String action) {
        return BLUE + "'" + MOUSE + " " + com.mythicmc.sandboxmc.core.text.CoreStrings.text(player, "cta.left", "action", action);
    }

    public static String shift(net.minestom.server.entity.Player player, String action) {
        return BLUE + SNEAK + MOUSE + " " + com.mythicmc.sandboxmc.core.text.CoreStrings.text(player, "cta.shift", "action", action);
    }

    private Cta() {
    }
}
