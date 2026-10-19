package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.engine.stat.StatServiceImpl;
import com.mythicmc.sandboxmc.text.Strings;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Each row is a {@code %stat_top_<n>_<key>%} token the hologram refresh loop re-resolves; the token forces the value
 * white.
 */
public final class LeaderboardHologramPreset {

    // Vibrant hues readable against sky; no pastels, no destructive red, not the server colour.
    private static final String[] PALETTE = {
            "#54b4f0",
            "#7be05d",
            "#fcca56",
            "#f59042",
            "#b388ff",
            "#4dd0e1",
            "#ff8fab",
            "#a3e635",
            "#ffd166",
            "#5eead4"
    };

    private LeaderboardHologramPreset() {
    }

    public static String randomColor() {
        return PALETTE[ThreadLocalRandom.current().nextInt(PALETTE.length)];
    }

    public static List<String> lines(String key, String color) {
        List<String> lines = new ArrayList<>();
        lines.add(color + "★ " + Style.smallCaps(Strings.text("menu.leaderboard-hologram-preset.top", "key", key)));
        for (int n = 1; n <= StatServiceImpl.LEADERBOARD_LINES; n++) {
            lines.add(color + "%stat_top_" + n + "_" + key + "%");
        }
        return lines;
    }
}
