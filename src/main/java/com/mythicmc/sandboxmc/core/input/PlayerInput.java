package com.mythicmc.sandboxmc.core.input;

import com.mythicmc.sandboxmc.core.auth.Names;
import com.mythicmc.sandboxmc.core.text.CoreStrings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The one gate every text-input field on the server submits through. A field calls
 * {@link #rejects} once at completion and gets the whole moderation stack; there is nothing else to
 * wire, and no surface has to know what moderation is made of.
 *
 * <h2>The wordlist tier, and the player-field flag</h2>
 *
 * <p>Every field, always, is checked against the blocked wordlists. That tier is certain, costs
 * nothing and stores nothing, so it is not optional and there is no way to turn it off: a slur
 * typed into a number box is still refused.</p>
 *
 * <p>A field declares itself a player field through {@code isPlayerField(true)} when it collects
 * prose that a human wrote and other humans will read: a hologram line, an NPC name, a house
 * description. The flag reaches the gate for a second, scoring tier, but the gate installed today
 * ({@code InteractionModule}) ignores it, so every field gets the wordlist tier only.</p>
 *
 * <p>The default is false on purpose: a scorer pointed at a coordinate, a warp id, a page number or
 * a password only scores noise, and could record a secret. A field that should have declared itself
 * and did not is still wordlist-blocked, never an unfiltered surface.</p>
 *
 * <h2>Wiring</h2>
 *
 * <p>{@code InteractionModule} sets the gate once at startup, which covers every input surface with
 * no further calls. With nothing installed every field is refused and logged: an unwired server must
 * not run an unfiltered surface.</p>
 */
public final class PlayerInput {

    private static final Logger LOG = LoggerFactory.getLogger(PlayerInput.class);

    /**
     * What the host plugs in to do the actual moderating. Warn the player inside it and return true
     * to refuse the submission, so the field keeps the text and lets them retype it.
     */
    @FunctionalInterface
    public interface Gate {
        boolean rejects(Player player, String text, Surface surface, boolean playerField);
    }

    private static volatile Gate gate;

    private PlayerInput() {
    }

    /** Install the host's moderation. Called once by {@code InteractionModule}; null clears it. */
    public static void setGate(Gate gate) {
        PlayerInput.gate = gate;
    }

    /** Whether anything is moderating. False means every field is refused. */
    public static boolean moderated() {
        return gate != null;
    }

    /**
     * Submit one field's text. Returns true when it must be refused, in which case the player has
     * already been told why and the caller must not store, apply or deliver the value.
     *
     * <p>Fails closed: with no gate installed, or a gate that throws, the text is refused, the
     * player is told to retry and the fault is logged. Field callers keep the text for the retype.</p>
     *
     * @param playerField true when this field carries player-authored prose; passed to the gate.
     *                    See the class doc for why this is not the default.
     */
    public static boolean rejects(Player player, String text, Surface surface, boolean playerField) {
        if (text == null || text.isBlank()) {
            return false;
        }
        Gate installed = gate;
        if (installed == null) {
            LOG.error("Input refused on {} for {}: no moderation gate is installed (InteractionModule installs it)",
                    surface, who(player));
            refuse(player);
            return true;
        }
        try {
            return installed.rejects(player, text, surface, playerField);
        } catch (Throwable t) {
            LOG.error("Input gate failed on {} for {}, text refused", surface, who(player), t);
            refuse(player);
            return true;
        }
    }

    private static void refuse(Player player) {
        if (player != null) {
            player.sendMessage(Component.text(CoreStrings.text(player, "moderation.unavailable"), NamedTextColor.RED));
        }
    }

    private static String who(Player player) {
        return player == null ? "no player" : Names.real(player) + " (" + player.getUuid() + ")";
    }
}
