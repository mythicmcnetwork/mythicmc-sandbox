package com.mythicmc.sandboxmc.scoreboard;

import com.mythicmc.sandboxmc.text.Strings;

import com.mythicmc.sandboxmc.ux.VisualIdentity;

import java.util.ArrayList;
import java.util.List;

/**
 * Default sidebar in a shared world, not owner-edited. Styling matches the tab list and Build Mode override.
 */
public final class WorldBoard {

    public static final String TITLE = VisualIdentity.BOARD_TITLE;

    private WorldBoard() {
    }

    public static List<String> lines() {
        List<String> lines = new ArrayList<>();
        lines.add(" ");
        lines.add(VisualIdentity.PRIMARY + VisualIdentity.PROFILE_LABEL);
        lines.add(VisualIdentity.PRIMARY + "🌎 &f%player%");
        lines.add("&8↳ &7%rank% &8• &7%player_ping%ms");
        lines.add("  ");
        lines.add(VisualIdentity.PRIMARY + VisualIdentity.WORLD_LABEL);
        lines.add(VisualIdentity.TARGET + "🌎 &f%world_name%");
        lines.add("&8↳ &7%world_type% &8• &7%world_biome%");
        lines.add("&8↳ &7%player_x%, %player_y%, %player_z%");
        lines.add("   ");
        lines.add(VisualIdentity.ONLINE + "● &f%online% &7" + Strings.text("scoreboard.world-board.online-label"));
        lines.add("    ");
        lines.add(VisualIdentity.INFRA + VisualIdentity.CREDIT);
        return lines;
    }
}
