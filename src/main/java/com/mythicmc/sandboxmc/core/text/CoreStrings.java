package com.mythicmc.sandboxmc.core.text;

import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;

import java.util.function.Function;

/** Player-facing copy for the {@code core} package: the {@code core.*} keys of strings.json. */
public final class CoreStrings {
    private static final String PREFIX = "core.";
    private static volatile Function<Player, String> languageResolver = player -> "en";

    private CoreStrings() {}

    /** The server supplies a cached, tick-safe resolver for each player's language preference. */
    public static void setLanguageResolver(Function<Player, String> resolver) {
        languageResolver = resolver == null ? player -> "en" : resolver;
    }

    public static String text(Player player, String key, Object... tokens) {
        return player == null ? Strings.text(PREFIX + key, tokens) : Strings.text(player, PREFIX + key, tokens);
    }

    /** English is used for console output and other recipient-free surfaces. */
    public static String text(String key, Object... tokens) {
        return Strings.text(PREFIX + key, tokens);
    }

    public static boolean has(String key) {
        return Strings.has(PREFIX + key);
    }

    public static String language(Player player) {
        return player == null ? "en" : languageResolver.apply(player);
    }
}
