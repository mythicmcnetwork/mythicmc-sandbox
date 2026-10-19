package com.mythicmc.sandboxmc.text;

import net.minestom.server.entity.Player;

import java.util.Locale;

/** A player's language, from their client locale: Spanish clients read "es", everyone else "en". */
public final class PlayerLanguage {

    private PlayerLanguage() {}

    public static String language(Player player) {
        if (player == null) return "en";
        Locale locale = player.getLocale();
        return locale != null && "es".equalsIgnoreCase(locale.getLanguage()) ? "es" : "en";
    }
}
