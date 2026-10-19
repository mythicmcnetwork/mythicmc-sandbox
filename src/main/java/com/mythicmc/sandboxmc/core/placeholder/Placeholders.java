package com.mythicmc.sandboxmc.core.placeholder;

import com.mythicmc.sandboxmc.core.auth.Names;
import com.mythicmc.sandboxmc.core.text.Text;
import net.kyori.adventure.text.Component;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The server's placeholder engine, the one place {@code %token%} text is resolved, so
 * scoreboards, holograms, NPC dialogue and menus all share one set of tokens instead of
 * each re-implementing substitution.
 *
 * <p>A placeholder is an id ({@code player_ping}) plus a function from a {@link Player} to
 * a string. {@link #setPlaceholders} swaps every known {@code %id%} in a line for its
 * value and leaves unknown tokens untouched; {@link #render} does that and then colours
 * the result with {@link Text#color}, so a resolver may return {@code &}/{@code &#RRGGBB}
 * codes (the rank prefix does - it serialises its gradient back to colour codes that
 * re-render identically).</p>
 *
 * <p>Call {@link #registerDefaults} once at startup for the base (vanilla) tokens. Custom
 * tokens - per-house stats, plot data - register later from anywhere with
 * {@link #register}; ids are matched case-insensitively against {@code [a-z0-9_]+}.</p>
 */
public final class Placeholders {

    /** A registered placeholder: its id, a one-line description, and how to resolve it. */
    public record Entry(String id, String description, Resolver resolver) {
    }

    /** Resolves a placeholder to text for a player. May embed {@code &} colour codes. */
    @FunctionalInterface
    public interface Resolver {
        String resolve(Player player);
    }

    private static final Pattern TOKEN = Pattern.compile("%([a-zA-Z0-9_]+)%");

    // Lookup map holds canonical ids AND short aliases (both resolvable). The ordered list
    // holds only canonical entries, so /placeholders lists each token once in a stable order.
    private static final Map<String, Entry> BY_ID = new ConcurrentHashMap<>();
    private static final List<Entry> LISTED = new CopyOnWriteArrayList<>();

    /** Register a placeholder. Overwrites any existing token with the same id. */
    public static void register(String id, String description, Resolver resolver) {
        Entry entry = new Entry(id.toLowerCase(Locale.ROOT), description, resolver);
        BY_ID.put(entry.id(), entry);
        LISTED.removeIf(e -> e.id().equals(entry.id()));
        LISTED.add(entry);
    }

    /** Register a short alias that resolves to the same value but is not listed on its own. */
    public static void alias(String id, String canonicalId) {
        Entry target = BY_ID.get(canonicalId.toLowerCase(Locale.ROOT));
        if (target != null) {
            BY_ID.put(id.toLowerCase(Locale.ROOT), target);
        }
    }

    /** True if {@code id} (without the surrounding %) is a known token. */
    public static boolean has(String id) {
        return BY_ID.containsKey(id.toLowerCase(Locale.ROOT));
    }

    /**
     * True if {@code text} contains at least one <em>known</em> {@code %token%}. A stray {@code %}
     * or an unregistered token doesn't count - so a caller (e.g. a hologram deciding whether to
     * bother with per-viewer rendering) only pays the cost when there's a real token to resolve.
     */
    public static boolean containsPlaceholder(String text) {
        if (text == null || text.indexOf('%') < 0) {
            return false;
        }
        Matcher m = TOKEN.matcher(text);
        while (m.find()) {
            if (has(m.group(1))) {
                return true;
            }
        }
        return false;
    }

    /** Every listed placeholder, in registration order - for {@code /placeholders}. */
    public static List<Entry> listed() {
        return List.copyOf(LISTED);
    }

    /** Resolve a single token (without %) for a player, or null if unknown. */
    public static String resolve(Player player, String id) {
        Entry entry = BY_ID.get(id.toLowerCase(Locale.ROOT));
        return entry == null ? null : safe(entry, player);
    }

    /** Replace every known {@code %token%} in {@code text}; unknown tokens are left as-is. */
    public static String setPlaceholders(Player player, String text) {
        if (text == null || text.isEmpty() || text.indexOf('%') < 0) {
            return text;
        }
        Matcher m = TOKEN.matcher(text);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            Entry entry = BY_ID.get(m.group(1).toLowerCase(Locale.ROOT));
            String value = entry == null ? m.group() : safe(entry, player);
            m.appendReplacement(out, Matcher.quoteReplacement(value));
        }
        m.appendTail(out);
        return out.toString();
    }

    /** Resolve {@code text}'s tokens and colour the result into a component. */
    public static Component render(Player player, String text) {
        return Text.color(setPlaceholders(player, text));
    }

    /**
     * Resolve only the player-independent tokens in {@code text} - for shared, view-for-all
     * surfaces with no single owning player, such as a a hologram.
     * Global tokens ({@code server_online}, {@code server_name}, any custom token that ignores
     * its player argument) resolve normally; a token that needs a player blanks itself (its
     * resolver throws on the null player and {@link #safe} swallows it), since a shared surface
     * has no correct per-viewer value to show.
     */
    public static String setPlaceholders(String text) {
        return setPlaceholders(null, text);
    }

    /** {@link #setPlaceholders(String)} then colours the result - the global form of {@link #render}. */
    public static Component render(String text) {
        return Text.color(setPlaceholders(text));
    }

    /** A broken resolver should blank its own token, never throw out of a whole line. */
    private static String safe(Entry entry, Player player) {
        try {
            String value = entry.resolver().resolve(player);
            return value == null ? "" : value;
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * Register the base (vanilla) placeholders plus the short aliases the project already
     * uses in scoreboards ({@code %player%}, {@code %online%} ...).
     */
    public static void registerDefaults() {
        // Player.
        // The shown name, not the username: a placeholder lands in text a player reads, and a
        // disguise that survives everywhere else would leak here.
        register("player_name", "The player's shown name (their nick while disguised)", Names::of);
        register("player_uuid", "The player's UUID", p -> p.getUuid().toString());
        register("player_ping", "The player's latency in milliseconds", p -> Integer.toString(p.getLatency()));
        register("player_health", "The player's current health, rounded", p -> Integer.toString(Math.round(p.getHealth())));
        register("player_food", "The player's food level", p -> Integer.toString(p.getFood()));
        register("player_level", "The player's experience level", p -> Integer.toString(p.getLevel()));
        register("player_gamemode", "The player's game mode", p -> capitalize(p.getGameMode().name()));
        register("player_x", "The player's block X coordinate", p -> Integer.toString(p.getPosition().blockX()));
        register("player_y", "The player's block Y coordinate", p -> Integer.toString(p.getPosition().blockY()));
        register("player_z", "The player's block Z coordinate", p -> Integer.toString(p.getPosition().blockZ()));

        // Server.
        register("server_name", "The current server's name", p -> "Sandbox");
        register("server_online", "Players online right now",
                p -> Integer.toString(MinecraftServer.getConnectionManager().getOnlinePlayerCount()));
        // Minestom has no built-in max-players cap (slots are unlimited), so we expose the
        // advertised limit as a constant - what scoreboards and "x/y online" lines want.
        register("server_max_players", "The server's advertised player slot count",
                p -> Integer.toString(MAX_PLAYERS));

        // Short aliases for the project's established tokens, so existing scoreboards
        // (the default boards use %player% and %online%) keep resolving.
        alias("player", "player_name");
        alias("online", "server_online");
        alias("server", "server_name");
        alias("max_players", "server_max_players");
    }

    /** Advertised player slot count (Minestom has no native cap; this is the advertised limit). */
    private static final int MAX_PLAYERS = 100;

    /** {@code &#rrggbb} so {@link Text#color} reads it as a hex colour. */
    private static String hex(int rgb) {
        return String.format("&#%06x", rgb & 0xFFFFFF);
    }

    /** {@code SURVIVAL} -> {@code Survival}. */
    private static String capitalize(String word) {
        if (word.isEmpty()) {
            return word;
        }
        return word.charAt(0) + word.substring(1).toLowerCase(Locale.ROOT);
    }

    private Placeholders() {
    }
}
