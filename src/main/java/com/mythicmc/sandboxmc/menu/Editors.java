package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.sign.SignInput;
import com.mythicmc.sandboxmc.sound.Sounds;
import net.minestom.server.entity.Player;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;

public final class Editors {

    private Editors() {
    }

    public static void promptInt(Player player, String label, int current, int min, int max,
                                 IntConsumer set, Runnable reopen) {
        ask(player, prompt(String.valueOf(current), label),
                text -> set.accept(Math.max(min, Math.min(max, Integer.parseInt(text)))), reopen);
    }

    public static void promptDouble(Player player, String label, double current, double min, double max,
                                    DoubleConsumer set, Runnable reopen) {
        ask(player, prompt(trim(current), label),
                text -> set.accept(Math.max(min, Math.min(max, Double.parseDouble(text)))), reopen);
    }

    /** Applies the typed text, or plays the fail sound when it is not a number; reopens either way. */
    private static void ask(Player player, List<String> lines, Consumer<String> apply, Runnable reopen) {
        SignInput.open(player, lines, text -> {
            try {
                apply.accept(text == null ? "" : text.trim());
                Sounds.success(player);
            } catch (NumberFormatException e) {
                Sounds.fail(player);
            }
            reopen.run();
        });
    }

    private static List<String> prompt(String value, String label) {
        return List.of(value, "↑ ↑ ↑ ↑ ↑", Style.smallCaps(label), "");
    }

    private static String trim(double value) {
        if (value == Math.rint(value) && !Double.isInfinite(value)) {
            return String.valueOf((long) value);
        }
        return String.valueOf(value);
    }
}
