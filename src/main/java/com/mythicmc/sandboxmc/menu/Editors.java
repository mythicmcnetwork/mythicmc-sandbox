package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.sign.SignInput;
import com.mythicmc.sandboxmc.sound.Sounds;
import net.minestom.server.entity.Player;

import java.util.List;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;

public final class Editors {

    private Editors() {
    }

    public static void promptInt(Player player, String label, int current, int min, int max,
                                 IntConsumer set, Runnable reopen) {
        SignInput.open(player, prompt(String.valueOf(current), label), text -> {
            String trimmed = text == null ? "" : text.trim();
            try {
                int parsed = Integer.parseInt(trimmed);
                int clamped = Math.max(min, Math.min(max, parsed));
                set.accept(clamped);
                Sounds.success(player);
            } catch (NumberFormatException e) {
                Sounds.fail(player);
            }
            reopen.run();
        });
    }

    public static void promptDouble(Player player, String label, double current, double min, double max,
                                    DoubleConsumer set, Runnable reopen) {
        SignInput.open(player, prompt(trim(current), label), text -> {
            String trimmed = text == null ? "" : text.trim();
            try {
                double parsed = Double.parseDouble(trimmed);
                double clamped = Math.max(min, Math.min(max, parsed));
                set.accept(clamped);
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
