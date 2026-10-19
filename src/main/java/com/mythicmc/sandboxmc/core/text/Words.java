package com.mythicmc.sandboxmc.core.text;

import java.util.Objects;
import java.util.function.Function;

/**
 * The words core says to a player, each under a key with its English written beside it, so a
 * strings source installed through {@link #use} can reword or translate them. Nothing installs one
 * today, so the English beside each key is what players read.
 *
 * <pre>{@code
 * Words.text("core.cta.click", "Click to {action}", "action", action);
 * }</pre>
 *
 * <p>A template is MiniMessage and a fill goes in as written, the way core concatenated it before, so
 * a caller escapes a value somebody typed exactly as it did then.</p>
 */
public final class Words {

    /** Where a server's own templates come from. Null for a key it has nothing under. */
    private static volatile Function<String, String> source = key -> null;

    private Words() {
    }

    /** Hand core a server's strings. Called once at boot, and read on every line after that. */
    public static void use(Function<String, String> templates) {
        source = Objects.requireNonNull(templates, "templates");
    }

    /** The template at a key, or the English beside it, with each {@code {name}} filled left to right. */
    public static String text(String key, String fallback, Object... fills) {
        String template = source.apply(key);
        String out = template == null ? fallback : template;
        for (int i = 0; i + 1 < fills.length; i += 2) {
            out = out.replace("{" + fills[i] + "}", String.valueOf(fills[i + 1]));
        }
        return out;
    }
}
