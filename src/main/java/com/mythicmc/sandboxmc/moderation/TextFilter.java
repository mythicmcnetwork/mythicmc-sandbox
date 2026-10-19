package com.mythicmc.sandboxmc.moderation;

import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;

/**
 * Every free player text (signs, holograms, scoreboard titles, NPC names...) is gated here before it
 * is stored. Slur and sexual tiers block; profanity does not (no chat-log sink). The input classes
 * (ChatInput, SignInput, AnvilInput) call rejectIfBlocked at completion, so call sites are covered.
 * Call load() once at startup.
 */
public final class TextFilter {

    private static volatile ChatModerator moderator;

    private TextFilter() {
    }

    public static void load() {
        moderator = new ChatModerator(WordLists.load());
    }

    public static boolean blocks(String text) {
        ChatModerator m = moderator;
        if (m == null || text == null || text.isBlank()) {
            return false;
        }
        return m.scan(text, null).blocked();
    }

    /**
     * Returns true when blocked (caller must NOT store the value): `if (rejectIfBlocked(p, t))
     * return;`
     */
    public static boolean rejectIfBlocked(Player player, String text) {
        if (!blocks(text)) {
            return false;
        }
        if (player != null) {
            Msg.cant(player, Strings.text("moderation.text-filter.blocked"));
        }
        return true;
    }
}
