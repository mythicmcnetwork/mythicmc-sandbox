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

import java.util.regex.Pattern;

/**
 * The server's text renderer. {@link #parse} reads MiniMessage with the palette tags, non-italic
 * (Minecraft italicizes GUI text otherwise). The legacy {@code &}/{@code &#RRGGBB} path is for ported
 * strings and for text a player typed; a legacy string treats {@code <tags>} as literal text.
 */
public final class Text {

    private static final MiniMessage MM = MiniMessage.builder().tags(TagResolver.builder()
            .resolver(TagResolver.standard())
            .tag("title", Tag.styling(TextColor.fromHexString("#FF518E")))
            .tag("brand", Tag.styling(TextColor.fromHexString("#FF266E")))
            .tag("infra", Tag.styling(TextColor.fromHexString("#EA799F")))
            .tag("cta", Tag.styling(TextColor.fromHexString("#FFE056")))
            .tag("lcta", Tag.styling(TextColor.fromHexString("#FFE056")))
            .tag("rcta", Tag.styling(NamedTextColor.AQUA))
            // Matches MiniText: the cross is part of the tag, so a blocked line is marked, not merely dimmed.
            .tag("!cta", Tag.preProcessParsed("<red>✘ "))
            .build()).build();

    /** A bare #RRGGBB not already prefixed with & or §: add the & so the legacy serializer reads it. */
    private static final Pattern BARE_HEX = Pattern.compile("(?i)(?<![&§])#([0-9a-f]{6})");
    /** A colour token {@link #color} consumes, for measuring visible length. */
    private static final Pattern COLOR_TOKEN = Pattern.compile("(?i)&?#[0-9a-f]{6}|&[0-9a-fk-or]");
    private static final LegacyComponentSerializer LEGACY =
            LegacyComponentSerializer.builder().character('&').hexColors().build();

    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";
    private static final String SMALL = "ᴀʙᴄᴅᴇғɢʜɪᴊᴋʟᴍɴᴏᴘQʀsᴛᴜᴠᴡxʏᴢ";

    private Text() {
    }

    public static Component parse(String miniMessage) {
        return miniMessage == null || miniMessage.isEmpty() ? Component.empty() : MM.deserialize("<!i>" + miniMessage);
    }

    /** Legacy text the server writes, forced non-italic. */
    public static Component legacy(String input) {
        return input == null || input.isEmpty() ? Component.empty()
                : color(input).decoration(TextDecoration.ITALIC, false);
    }

    /** Legacy text a player wrote: italics stay exactly as typed, since forcing them off discards their styling. */
    public static Component color(String input) {
        return input == null || input.isEmpty() ? Component.empty()
                : LEGACY.deserialize(BARE_HEX.matcher(input).replaceAll("&#$1"));
    }

    /** Back into the {@code &} form {@link #color} reads, so styled text survives embedding in a plain string. */
    public static String legacy(Component component) {
        return component == null ? "" : LEGACY.serialize(component);
    }

    /** Code points with colour codes removed, so a length limit counts only the letters a player sees. */
    public static int visibleLength(String input) {
        if (input == null || input.isEmpty()) {
            return 0;
        }
        String stripped = COLOR_TOKEN.matcher(input).replaceAll("");
        return stripped.codePointCount(0, stripped.length());
    }

    /** A per-letter gradient, for colours only known at runtime (MiniMessage's tag covers fixed templates). */
    public static Component gradient(String text, String fromHex, String toHex) {
        TextColor from = TextColor.fromHexString(fromHex);
        TextColor to = TextColor.fromHexString(toHex);
        int len = text.length();
        TextComponent.Builder out = Component.text();
        for (int i = 0; i < len; i++) {
            double t = len <= 1 ? 0.0 : (double) i / (len - 1);
            TextColor color = TextColor.color(mix(from.red(), to.red(), t), mix(from.green(), to.green(), t),
                    mix(from.blue(), to.blue(), t));
            out.append(Component.text(String.valueOf(text.charAt(i)), color).decoration(TextDecoration.BOLD, false));
        }
        return out.build();
    }

    private static int mix(int from, int to, double t) {
        return (int) Math.round(from + (to - from) * t);
    }

    /** ASCII letters to Unicode small caps; the style guide keeps these to titles and item names. */
    public static String smallCaps(String input) {
        StringBuilder out = new StringBuilder(input.length());
        for (char c : input.toLowerCase().toCharArray()) {
            int i = LOWER.indexOf(c);
            out.append(i >= 0 ? SMALL.charAt(i) : c);
        }
        return out.toString();
    }
}
