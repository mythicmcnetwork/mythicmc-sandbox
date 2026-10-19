package com.mythicmc.sandboxmc.scoreboard;

import com.mythicmc.sandboxmc.text.Strings;

import com.mythicmc.sandboxmc.util.AtomicWrite;
import com.mythicmc.sandboxmc.ux.VisualIdentity;
import com.google.gson.Gson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * A house's starting sidebar: a title and raw line strings (rendered and placeholders resolved only when shown).
 * No longer the live board: it seeds the {@code on_board} function ({@code house.BoardFunction}) for new houses ({@link #example}) and migrates old saved boards. Nothing writes {@code scoreboard.json} any more.
 */
public final class ScoreboardConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger(ScoreboardConfig.class);
    private static final Gson GSON = new Gson();

    public static final int MAX_LINES = 15;

    private String title = VisualIdentity.BOARD_TITLE;
    private List<String> lines = new ArrayList<>();

    private transient Path file;

    private ScoreboardConfig() {
    }

    static List<String> example() {
        List<String> lines = new ArrayList<>();
        lines.add(" ");
        lines.add(VisualIdentity.PRIMARY + VisualIdentity.PROFILE_LABEL);
        lines.add(VisualIdentity.PRIMARY + "🌎 &f%player%");
        lines.add("&8↳ &7Ping &f%player_ping%ms");
        lines.add("  ");
        lines.add(VisualIdentity.PRIMARY + VisualIdentity.SANDBOX_LABEL);
        lines.add(VisualIdentity.SELECTION + "⌂ &f%house_name%");
        lines.add("&8↳ &7" + Strings.text("scoreboard.config.slot-label") + " %house_slot% &8• " + VisualIdentity.CTA + "★ &f%house_stars%");
        lines.add(Strings.text("scoreboard.config.npcs-functions"));
        lines.add("   ");
        lines.add(VisualIdentity.ONLINE + "● &f%online% &7" + Strings.text("scoreboard.config.online-label"));
        lines.add("    ");
        lines.add(VisualIdentity.INFRA + VisualIdentity.CREDIT);
        return lines;
    }

    public static ScoreboardConfig load(Path houseDir) {
        Path file = houseDir.resolve("scoreboard.json");
        ScoreboardConfig config = new ScoreboardConfig();
        if (Files.exists(file)) {
            try {
                ScoreboardConfig loaded = GSON.fromJson(Files.readString(file), ScoreboardConfig.class);
                if (loaded != null) {
                    config = loaded;
                }
            } catch (IOException | RuntimeException e) {
                LOGGER.warn("Failed to read scoreboard from {}: {}", file, e.getMessage());
            }
        } else {
            config.lines = example();
        }
        if (config.lines == null) {
            config.lines = new ArrayList<>();
        }
        config.file = file;
        return config;
    }

    public boolean save() {
        if (file == null) {
            return true;
        }
        try {
            Files.createDirectories(file.getParent());
            AtomicWrite.writeString(file, GSON.toJson(this));
            return true;
        } catch (IOException e) {
            LOGGER.error("Failed to write scoreboard to {}: {}", file, e.getMessage());
            return false;
        }
    }

    public String title() {
        return title;
    }

    public List<String> lines() {
        return lines;
    }
}
