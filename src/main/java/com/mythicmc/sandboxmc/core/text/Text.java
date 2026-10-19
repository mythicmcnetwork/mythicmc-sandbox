package com.mythicmc.sandboxmc.core.text;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The server's text renderer, built on Adventure. The primary path is
 * {@link #parse(String)}, which reads MiniMessage with the custom tags registered
 * ({@code <title>}, {@code <brand>}, {@code <infra>}, {@code <cta>}, {@code <lcta>},
 * {@code <rcta>}) so every player-facing string reads in one shared vocabulary. Every string is forced non-italic by default (Minecraft italicizes GUI
 * text otherwise).
 *
 * <p>MiniMessage is Adventure's own format and far more flexible than legacy codes (gradients,
 * hover, click, nested styling), so new code should reach for {@link #parse}. The legacy
 * {@code &}/{@code &#RRGGBB} path in {@link #legacy(String)} stays only for translation strings
 * carried over verbatim; do not mix the two formats in one string, a legacy string treats
 * {@code <tags>} as literal text.</p>
 */
public final class Text {

    /**
     * The custom tags on top of MiniMessage's standard set. Each resolves to a
     * {@link Palette} color so a palette change ships from one place. Registered once here and
     * shared by every {@link #parse} call.
     */
    public static final TagResolver TAGS = TagResolver.builder()
            .resolver(TagResolver.standard())
            .tag("title", Tag.styling(Palette.TITLE))
            .tag("brand", Tag.styling(Palette.BRAND))
            .tag("infra", Tag.styling(Palette.INFRA))
            .tag("cta", Tag.styling(Palette.CTA))
            .tag("lcta", Tag.styling(Palette.CTA))
            .tag("rcta", Tag.styling(Palette.RCTA))
            // The refusal, Kloon's definition verbatim, matching MiniText so a blocked line renders
            // the same through either. It is
            // preProcessParsed rather than styling because the cross is part of the tag: a state a
            // player cannot act on is marked, not merely dimmed, and the whole line stays red.
            .tag("!cta", Tag.preProcessParsed("<red>✘ "))
            .build();

    private static final MiniMessage MM = MiniMessage.builder().tags(TAGS).build();

    /**
     * Read a MiniMessage string with the custom tags and render it non-italic. This is the
     * default renderer for every new player-facing string.
     */
    public static Component parse(String miniMessage) {
        if (miniMessage == null || miniMessage.isEmpty()) {
            return Component.empty();
        }
        return MM.deserialize("<!i>" + miniMessage);
    }

    /**
     * Escape MiniMessage tags in player-controlled input so a chosen name or chat line can be
     * safely dropped inside a {@link #parse} template without the player injecting styling.
     */
    public static String escape(String input) {
        return input == null ? "" : MM.escapeTags(input);
    }

    // A bare #RRGGBB not already prefixed with & or the section sign: add the & so the legacy
    // serializer's hex support reads it, matching the old helper that accepted both forms.
    private static final Pattern BARE_HEX = Pattern.compile("(?i)(?<![&§])#([0-9a-f]{6})");

    // A colour token color() consumes: &#RRGGBB or bare #RRGGBB hex, or a legacy & code
    // (&c, &l, &r ...). Used to measure the visible length of authored text, colours free.
    private static final Pattern COLOR_TOKEN = Pattern.compile("(?i)&?#[0-9a-f]{6}|&[0-9a-fk-or]");

    // The md_5 §x§r§r§g§g§b§b hex form, one per gradient colour.
    private static final Pattern X_HEX = Pattern.compile(
            "(?i)§x§([0-9a-f])§([0-9a-f])§([0-9a-f])§([0-9a-f])§([0-9a-f])§([0-9a-f])");

    private static final LegacyComponentSerializer LEGACY =
            LegacyComponentSerializer.builder().character('&').hexColors().build();

    // Decoder for section-sign strings, including the unusual §x repeated hex form.
    private static final LegacyComponentSerializer STORED = LegacyComponentSerializer.builder()
            .character('§').hexColors().useUnusualXRepeatedCharacterHexFormat().build();

    private Text() {
    }

    /**
     * Legacy {@code &}/{@code &#RRGGBB} styled text to an Adventure component, non-italic. Kept
     * for strings carried over in that format; new strings should use {@link #parse}. Prefer the
     * custom tags over raw hex where a tag exists.
     */
    public static Component legacy(String input) {
        if (input == null || input.isEmpty()) {
            return Component.empty();
        }
        String normalized = BARE_HEX.matcher(input).replaceAll("&#$1");
        return LEGACY.deserialize(normalized).decoration(TextDecoration.ITALIC, false);
    }

    /**
     * Alias of {@link #legacy(String)} kept so existing callers that pass {@code &} strings keep
     * working. New code should call {@link #parse} (MiniMessage) or {@link #legacy} explicitly.
     *
     * @deprecated prefer {@link #parse(String)} for new strings, or {@link #legacy(String)} when
     *     the string is a ported {@code &}-formatted translation.
     */
    @Deprecated
    public static Component component(String input) {
        return legacy(input);
    }

    /**
     * Legacy styled text to a component, leaving italics exactly as written.
     *
     * <p>The one difference from {@link #legacy(String)}, which forces non-italic. That force is
     * right for item names and lore, where Minecraft italicises by default and every string would
     * otherwise have to say so. It is wrong for text a player authored, because it silently discards
     * an italic they asked for. So both exist: {@code legacy} for text the server writes, this for
     * text a player wrote and can style.</p>
     */
    public static Component color(String input) {
        if (input == null || input.isEmpty()) {
            return Component.empty();
        }
        return LEGACY.deserialize(BARE_HEX.matcher(input).replaceAll("&#$1"));
    }

    /**
     * A component back into the {@code &} / {@code &#RRGGBB} form {@link #color} reads, so styled
     * text (a rank's gradient prefix, say) can be embedded in a plain string and re-coloured
     * identically when the line is finally rendered.
     */
    public static String legacy(Component component) {
        return component == null ? "" : LEGACY.serialize(component);
    }

    /**
     * The visible length of {@code input}: its characters with colour codes ({@code &c},
     * {@code &#RRGGBB}, bare {@code #RRGGBB}) removed, so a length limit counts only the letters a
     * player sees and never the formatting they add. Counts code points, so an emoji is one.
     */
    public static int visibleLength(String input) {
        if (input == null || input.isEmpty()) {
            return 0;
        }
        String stripped = COLOR_TOKEN.matcher(input).replaceAll("");
        return stripped.codePointCount(0, stripped.length());
    }

    /**
     * Decode a section-sign string in the md_5 {@code ChatColor} form, which spells a hex colour as
     * the BungeeCord {@code §x§r§r§g§g§b§b} sequence rather than as one code.
     */
    public static Component fromStored(String input) {
        return (input == null || input.isEmpty()) ? Component.empty() : STORED.deserialize(input);
    }

    /**
     * The single solid colour out of a section-sign colour string, read as the {@code §x} hex of
     * its first colour. Falls back to white when the string is not a
     * colour at all, because a missing colour should render plainly rather than throw.
     */
    public static TextColor storedColor(String input) {
        if (input == null || input.isEmpty()) {
            return NamedTextColor.WHITE;
        }
        Matcher m = X_HEX.matcher(input);
        if (m.find()) {
            TextColor c = TextColor.fromHexString(
                    "#" + m.group(1) + m.group(2) + m.group(3) + m.group(4) + m.group(5) + m.group(6));
            if (c != null) {
                return c;
            }
        }
        TextColor c = STORED.deserialize(input).color();
        return c != null ? c : NamedTextColor.WHITE;
    }

    /**
     * {@code text} as a smooth per-letter gradient from {@code fromHex} to {@code toHex}.
     *
     * <p>MiniMessage has a {@code <gradient>} tag and {@link #parse} is the better route when the
     * string is a fixed template. This exists for colours only known at runtime, such as a name
     * tinted from a base colour, built one letter at a time.</p>
     *
     * <p>A gradient is for the brand wordmark, not for names. In the house style a gamemode, an
     * NPC, an item or a player name takes one flat colour so it stays one thing at a glance.</p>
     */
    public static Component gradient(String text, String fromHex, String toHex) {
        return gradient(text, fromHex, toHex, false);
    }

    public static Component gradient(String text, String fromHex, String toHex, boolean bold) {
        if (text == null || text.isEmpty()) {
            return Component.empty();
        }
        int[] from = rgb(fromHex);
        int[] to = rgb(toHex);
        int len = text.length();
        TextComponent.Builder out = Component.text();
        for (int i = 0; i < len; i++) {
            double t = len <= 1 ? 0.0 : (double) i / (len - 1);
            int r = (int) Math.round(from[0] + (to[0] - from[0]) * t);
            int g = (int) Math.round(from[1] + (to[1] - from[1]) * t);
            int b = (int) Math.round(from[2] + (to[2] - from[2]) * t);
            out.append(Component.text(String.valueOf(text.charAt(i)), TextColor.color(r, g, b))
                    .decoration(TextDecoration.BOLD, bold));
        }
        return out.build();
    }

    private static int[] rgb(String hex) {
        String h = hex.replace("#", "").replace("&", "");
        return new int[] {
                Integer.parseInt(h.substring(0, 2), 16),
                Integer.parseInt(h.substring(2, 4), 16),
                Integer.parseInt(h.substring(4, 6), 16),
        };
    }

    // Small-caps forms of a-z. The style guide restricts these to titles and item names
    // (never chat/action bars), so callers reach for smallCaps() there only.
    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";
    private static final String SMALL = "ᴀʙᴄᴅᴇғɢʜɪᴊᴋʟᴍɴᴏᴘQʀsᴛᴜᴠᴡxʏᴢ";

    /** Map ASCII letters to Unicode small-caps; other characters pass through. */
    public static String smallCaps(String input) {
        if (input == null) {
            return "";
        }
        StringBuilder out = new StringBuilder(input.length());
        for (char c : input.toLowerCase().toCharArray()) {
            int i = LOWER.indexOf(c);
            out.append(i >= 0 ? SMALL.charAt(i) : c);
        }
        return out.toString();
    }

    /**
     * A progress bar per the style guide: gray brackets, green for the filled part and gray for
     * the remaining part, drawn with the large-square glyph. Returns a MiniMessage string for
     * {@link #parse}. {@code fraction} is clamped to 0..1.
     */
    public static String progressBar(double fraction, int segments) {
        int filled = (int) Math.round(Math.max(0.0, Math.min(1.0, fraction)) * segments);
        StringBuilder sb = new StringBuilder("<dark_gray>[<green>");
        for (int i = 0; i < segments; i++) {
            if (i == filled) {
                sb.append("<gray>");
            }
            sb.append("⬛");
        }
        return sb.append("<dark_gray>]").toString();
    }

    public static String progressBar(double fraction) {
        return progressBar(fraction, 10);
    }

    /**
     * The arrow that marks the current choice in a filter/sort control. Kept here as the single
     * source of truth: change it once and every menu's sort and filter controls update on the
     * next build.
     */
    public static final String SELECT_ARROW = "➜";

    /**
     * One line of a filter/sort control's "Options:" list, per the style guide: the option is
     * coloured to its meaning, and the current choice is prefixed with a same-coloured
     * {@link #SELECT_ARROW} (others get matching padding so the labels stay aligned). The colour
     * is a MiniMessage tag such as {@code <green>} for {@link #parse}.
     */
    public static String optionLine(String colour, boolean current, String label) {
        return colour + (current ? SELECT_ARROW + " " : "   ") + label;
    }
}
