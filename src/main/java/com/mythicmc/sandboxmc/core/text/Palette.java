package com.mythicmc.sandboxmc.core.text;

import net.kyori.adventure.text.format.TextColor;

/**
 * The brand color tokens, the one place the core package keeps the palette. These are the same
 * literals the sandbox carries in its own {@code VisualIdentity}, so a palette change must land in
 * both.
 *
 * <p>Prefer the {@code <title>}, {@code <brand>} and {@code <cta>} tags via {@link Text#parse}
 * for player-facing strings, so intent stays readable; reach for these constants only when code
 * needs the raw {@link TextColor} (a scoreboard line, a gradient stop, a boss bar).</p>
 */
public final class Palette {

    /** Primary brand pink, the main accent (the {@code <brand>} tag). */
    public static final String BRAND_HEX = "#FF266E";
    /** Title/name pink, menu titles and item names (the {@code <title>} tag). */
    public static final String TITLE_HEX = "#FF518E";
    /** Secondary infrastructure accent (the {@code <infra>} tag). */
    public static final String INFRA_HEX = "#EA799F";
    /** Call-to-action yellow, "click to do X" (the {@code <cta>} / {@code <lcta>} tags). */
    public static final String CTA_HEX = "#FFE056";
    /** Presence green: online, remote/relay. */
    public static final String ONLINE_HEX = "#9DFF26";
    /** Target green (a creative snipe target). */
    public static final String TARGET_HEX = "#D2FF63";
    /** Selection mint. */
    public static final String SELECTION_HEX = "#A8FFE7";

    public static final TextColor BRAND = TextColor.fromHexString(BRAND_HEX);
    public static final TextColor TITLE = TextColor.fromHexString(TITLE_HEX);
    public static final TextColor INFRA = TextColor.fromHexString(INFRA_HEX);
    public static final TextColor CTA = TextColor.fromHexString(CTA_HEX);
    public static final TextColor ONLINE = TextColor.fromHexString(ONLINE_HEX);
    public static final TextColor TARGET = TextColor.fromHexString(TARGET_HEX);
    public static final TextColor SELECTION = TextColor.fromHexString(SELECTION_HEX);

    /** The aqua the {@code <rcta>} tag resolves to, a secondary or right-click action. */
    public static final TextColor RCTA = net.kyori.adventure.text.format.NamedTextColor.AQUA;

    private Palette() {
    }
}
