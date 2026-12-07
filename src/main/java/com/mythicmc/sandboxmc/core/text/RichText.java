package com.mythicmc.sandboxmc.core.text;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.object.ObjectContents;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Player-authored text: everything {@link Text#color(String)} reads, plus two brace tokens.
 * {@code {#RRGGBB:#RRGGBB}} paints a gradient of one to four colours up to the next gradient token or the end
 * (overriding legacy colours, keeping decorations). {@code {icon:diamond_sword}} draws an item sprite from the
 * {@code minecraft:blocks} atlas; the server has no assets, so the sprite is a best guess ({@code item/<id>},
 * {@code block/<id>}, or the flat-item tables) and a miss draws the missing-texture square. A token that does
 * not resolve is left as typed, so a typo shows itself.
 */
public final class RichText {

    /** Marks where a token sat during the legacy pass; a Unicode noncharacter, so never typed (unlike private-use glyphs). */
    private static final char SENTINEL = '﷐';

    /** How many tokens one string may hold. Past this they are left as literal text. */
    private static final int MAX_TOKENS = 32;

    /** Loose on purpose: a near-token is kept as a {@link Literal}, so the legacy pass cannot eat its {@code #RRGGBB}. */
    private static final Pattern TOKEN = Pattern.compile("\\{(icon:[^{}]*|#[^{}]*)\\}");

    private static final Pattern GRADIENT_SPEC =
            Pattern.compile("#[0-9A-Fa-f]{6}(?::#[0-9A-Fa-f]{6}){0,3}");

    private static final Pattern ICON_SPEC = Pattern.compile("[A-Za-z0-9_]+(?::[A-Za-z0-9_]+)?");

    /** The atlas holding every {@code item/} and {@code block/} texture. */
    private static final Key ATLAS = Key.key("minecraft", "blocks");

    /**
     * Block items whose icon is a flat {@code item/} texture rather than their block texture,
     * because vanilla draws them from a generated item model.
     */
    private static final Set<String> FLAT_ITEMS = Set.of(
            "cake", "cauldron", "hopper", "brewing_stand", "comparator", "repeater",
            "flower_pot", "decorated_pot", "lever", "bell", "item_frame", "glow_item_frame",
            "redstone", "string", "nether_wart", "wheat", "carrot", "potato", "beetroot",
            "bamboo", "kelp", "sweet_berries", "glow_berries", "cocoa_beans",
            "melon_seeds", "pumpkin_seeds", "beetroot_seeds", "torchflower_seeds", "pitcher_pod");

    /** Whole families of block items drawn from a flat {@code item/} texture. */
    private static final List<String> FLAT_SUFFIXES = List.of("_door", "_bed", "_sign", "_banner");

    private RichText() {
    }

    /** Renders legacy codes, gradients and item icons; italics stay as written, like {@link Text#color(String)}. */
    public static Component render(String input) {
        if (input == null || input.isEmpty()) {
            return Component.empty();
        }
        String source = stripSentinels(input);
        List<Token> tokens = new ArrayList<>();
        String masked = mask(source, tokens);
        if (tokens.isEmpty()) {
            return Text.color(source);
        }
        return assemble(flatten(Text.color(masked)), tokens);
    }

    /**
     * {@code source} with every token it holds replaced by its sentinel, filling {@code tokens} in
     * the order they appear. A token that does not resolve is left alone, so it survives into the
     * legacy pass as ordinary text.
     */
    private static String mask(String source, List<Token> tokens) {
        StringBuilder masked = new StringBuilder(source.length());
        Matcher matcher = TOKEN.matcher(source);
        int copied = 0;
        while (matcher.find() && tokens.size() < MAX_TOKENS) {
            masked.append(source, copied, matcher.start()).append((char) (SENTINEL + tokens.size()));
            tokens.add(resolve(matcher.group(1), matcher.group()));
            copied = matcher.end();
        }
        return masked.append(source, copied, source.length()).toString();
    }

    /** The token {@code spec} asks for, or its own text back when it does not resolve to one. */
    private static Token resolve(String spec, String raw) {
        Token token = spec.startsWith("icon:")
                ? icon(spec.substring("icon:".length()))
                : gradient(spec);
        return token == null ? new Literal(raw) : token;
    }

    /** Drop any sentinel a player managed to paste in, so only our own markers are ever read. */
    private static String stripSentinels(String input) {
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c >= SENTINEL && c < SENTINEL + MAX_TOKENS) {
                return input.replaceAll("[\\x{FDD0}-\\x{FDEF}]", "");
            }
        }
        return input;
    }

    private static Token gradient(String spec) {
        if (!GRADIENT_SPEC.matcher(spec).matches()) {
            return null;
        }
        List<TextColor> stops = new ArrayList<>(4);
        for (String hex : spec.split(":")) {
            stops.add(TextColor.fromHexString(hex.toLowerCase()));
        }
        return new Gradient(List.copyOf(stops));
    }

    private static Token icon(String id) {
        if (!ICON_SPEC.matcher(id).matches()) {
            return null;
        }
        String key = id.toLowerCase();
        Material material;
        try {
            material = Material.fromKey(key.indexOf(':') < 0 ? "minecraft:" + key : key);
        } catch (RuntimeException malformed) {
            return null;
        }
        return material == null ? null : new Icon(sprite(material));
    }

    /** The sprite an item draws as. See the class note on why this is a guess. */
    private static Key sprite(Material material) {
        Key key = material.key();
        String path = key.value();
        return Key.key(key.namespace(), directory(material, path) + path);
    }

    private static String directory(Material material, String path) {
        if (material.block() == null || FLAT_ITEMS.contains(path)) {
            return "item/";
        }
        for (String suffix : FLAT_SUFFIXES) {
            if (path.endsWith(suffix)) {
                return "item/";
            }
        }
        return "block/";
    }

    // --- assembly ------------------------------------------------------------

    /** One rendered character and the style the legacy pass gave it. */
    private record Glyph(int codePoint, Style style) {
    }

    private sealed interface Token permits Gradient, Icon, Literal {
    }

    private record Gradient(List<TextColor> stops) implements Token {

        /** The colour {@code fraction} of the way along the run, 0 to 1. */
        TextColor at(double fraction) {
            if (stops.size() == 1) {
                return stops.getFirst();
            }
            double scaled = fraction * (stops.size() - 1);
            int segment = Math.min((int) scaled, stops.size() - 2);
            return TextColor.lerp((float) (scaled - segment), stops.get(segment), stops.get(segment + 1));
        }
    }

    private record Icon(Key sprite) implements Token {
    }

    /** A brace that looked like a token and was not one. It draws its own text, as typed. */
    private record Literal(String raw) implements Token {
    }

    /**
     * The rendered component as a flat list of characters, each carrying the style in force where it
     * sits. Flattening is what lets a gradient paint across text the legacy pass has already styled:
     * the bold and the italics survive on the glyph, and only the colour is replaced.
     */
    private static List<Glyph> flatten(Component component) {
        List<Glyph> glyphs = new ArrayList<>();
        flatten(component, Style.empty(), glyphs);
        return glyphs;
    }

    private static void flatten(Component component, Style inherited, List<Glyph> out) {
        Style style = component.style().merge(inherited, Style.Merge.Strategy.IF_ABSENT_ON_TARGET);
        if (component instanceof TextComponent text) {
            text.content().codePoints().forEach(codePoint -> out.add(new Glyph(codePoint, style)));
        }
        for (Component child : component.children()) {
            flatten(child, style, out);
        }
    }

    private static Component assemble(List<Glyph> glyphs, List<Token> tokens) {
        TextColor[] painted = paint(glyphs, tokens);
        TextComponent.Builder out = Component.text();
        StringBuilder run = new StringBuilder();
        Style runStyle = Style.empty();
        for (int i = 0; i < glyphs.size(); i++) {
            Glyph glyph = glyphs.get(i);
            Token token = tokenAt(glyph, tokens);
            if (token instanceof Icon icon) {
                // Unstyled on purpose: a sprite is drawn from its own texture, so a colour or a bold
                // around it would only ride along in the packet without changing anything.
                runStyle = flush(out, run, runStyle);
                out.append(Component.object(ObjectContents.sprite(ATLAS, icon.sprite())));
                continue;
            }
            if (token instanceof Gradient) {
                continue; // a gradient marker draws nothing of its own
            }
            Style style = painted[i] == null ? glyph.style() : glyph.style().color(painted[i]);
            if (!run.isEmpty() && !style.equals(runStyle)) {
                flush(out, run, runStyle);
            }
            runStyle = style;
            if (token instanceof Literal literal) {
                run.append(literal.raw());
            } else {
                run.appendCodePoint(glyph.codePoint());
            }
        }
        flush(out, run, runStyle);
        return out.build();
    }

    /**
     * The colour every glyph takes from the gradient in force over it, or null where none is. A
     * gradient runs to the next gradient token or the end, and spreads over the characters in the
     * run only - an icon inside one keeps its own colours, since a sprite is not tinted by text
     * colour.
     */
    private static TextColor[] paint(List<Glyph> glyphs, List<Token> tokens) {
        TextColor[] painted = new TextColor[glyphs.size()];
        int i = 0;
        while (i < glyphs.size()) {
            if (!(tokenAt(glyphs.get(i), tokens) instanceof Gradient gradient)) {
                i++;
                continue;
            }
            int end = i + 1;
            while (end < glyphs.size() && !(tokenAt(glyphs.get(end), tokens) instanceof Gradient)) {
                end++;
            }
            List<Integer> run = new ArrayList<>(end - i);
            for (int k = i + 1; k < end; k++) {
                if (!(tokenAt(glyphs.get(k), tokens) instanceof Icon)) {
                    run.add(k);
                }
            }
            for (int p = 0; p < run.size(); p++) {
                painted[run.get(p)] = gradient.at(run.size() == 1 ? 0.0 : (double) p / (run.size() - 1));
            }
            i = end;
        }
        return painted;
    }

    private static Token tokenAt(Glyph glyph, List<Token> tokens) {
        int index = glyph.codePoint() - SENTINEL;
        return index >= 0 && index < tokens.size() ? tokens.get(index) : null;
    }

    /** Close the pending run of same-styled characters onto {@code out}. */
    private static Style flush(TextComponent.Builder out, StringBuilder run, Style style) {
        if (!run.isEmpty()) {
            out.append(Component.text(run.toString()).style(style));
            run.setLength(0);
        }
        return style;
    }
}
