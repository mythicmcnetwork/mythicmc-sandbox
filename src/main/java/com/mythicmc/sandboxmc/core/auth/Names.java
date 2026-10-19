package com.mythicmc.sandboxmc.core.auth;

import net.minestom.server.entity.Player;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;

/**
 * What a player is called, everywhere a player reads a name. {@code Names.of(player)} is the shown
 * name: the disguise from the installed nick lookup when they are nicked, their real username when
 * they are not, resolved on the spot.
 *
 * <pre>{@code
 * Feedback.success(actor, "Teleported", "<gray>To <green>" + Names.of(target) + "<gray>.");
 * }</pre>
 *
 * <p>This is the only name that belongs in a chat line, a menu, a tab row, a hologram, a broadcast or
 * a suggestion. {@code player.getUsername()} in any of those is the bug that leaks a disguise, and it
 * leaks it to everyone at once. Where the real account genuinely is the subject, a stat row keyed to a
 * Mojang account, a moderation record, an audit line, say so with {@link #real} rather than reaching
 * past this class, so the two intentions read differently at a glance.</p>
 *
 * <p>{@link #source} installs the nick lookup. Nothing in this server calls it yet, so nobody is
 * disguised and the shown name is simply the username.</p>
 */
public final class Names {

    // No nicks until something calls source(): nobody is disguised, so the shown name is the real one.
    private static volatile Function<UUID, String> nicks = uuid -> null;

    private Names() {
    }

    /**
     * Install the nick lookup behind {@link #of}. Call once at startup.
     */
    public static void source(Function<UUID, String> lookup) {
        nicks = Objects.requireNonNull(lookup, "nick lookup");
    }

    /** The name this player is shown under: their nick while disguised, else their real username. */
    @SuppressForbidden
    public static String of(Player player) {
        String nick = nicks.apply(player.getUuid());
        return nick != null ? nick : player.getUsername();
    }

    /** Whether this player is wearing a disguise, so a surface can say so where only they can see it. */
    public static boolean nicked(Player player) {
        return nicks.apply(player.getUuid()) != null;
    }

    /**
     * The real Mojang username, disguise or not. For records, logs and anything keyed to the account
     * rather than to the person others see. Never for something a player reads.
     */
    @SuppressForbidden
    public static String real(Player player) {
        return player.getUsername();
    }
}
