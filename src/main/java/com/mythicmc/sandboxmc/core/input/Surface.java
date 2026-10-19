package com.mythicmc.sandboxmc.core.input;

/**
 * Where a piece of player text was typed. It rides along with every submission so the offense log
 * records what kind of field a line came from, and so a future rule can treat a sign differently
 * from public chat without the call site changing shape.
 *
 * <p>This is the surface, not the sensitivity. Whether a field's text is player-authored prose
 * worth scoring is the separate {@code isPlayerField} flag, because the two are independent: a sign
 * can hold a hologram line (prose) or a warp id (not), and both are {@link #SIGN}.</p>
 */
public enum Surface {

    /** Public chat, and the chat-capture prompts that borrow it. */
    CHAT,

    /** A command line, which is a text field whenever it takes free text ({@code /nick}, {@code /msg}). */
    COMMAND,

    /** The virtual sign editor: {@code SignUX}, {@code SignPrompt}. */
    SIGN,

    /** The anvil rename box. */
    ANVIL,

    /** Text typed into a menu control, for example a search query. */
    MENU,

    /** Anything else the server collects text through. */
    OTHER
}
