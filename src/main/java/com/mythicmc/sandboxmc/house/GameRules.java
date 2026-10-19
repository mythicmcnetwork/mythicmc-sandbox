package com.mythicmc.sandboxmc.house;

import com.mythicmc.sandboxmc.util.AtomicWrite;
import com.google.gson.Gson;
import net.minestom.server.entity.GameMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Stored choice only; enforcement is in GameRuleService. */
public final class GameRules {

    private static final Logger LOGGER = LoggerFactory.getLogger(GameRules.class);
    private static final Gson GSON = new Gson();

    private static final GameMode DEFAULT_GAMEMODE = GameMode.ADVENTURE;

    private Map<String, Boolean> rules = new HashMap<>();
    private String defaultGamemode = DEFAULT_GAMEMODE.name();
    private String pvpStyle = PvpStyle.MODERN.id();

    private transient Path file;

    private GameRules() {
    }

    public static GameRules load(Path houseDir) {
        Path file = houseDir.resolve("gamerules.json");
        GameRules config = new GameRules();
        if (Files.exists(file)) {
            try {
                GameRules loaded = GSON.fromJson(Files.readString(file), GameRules.class);
                if (loaded != null) {
                    config = loaded;
                }
            } catch (IOException | RuntimeException e) {
                LOGGER.warn("Failed to read gamerules from {}: {}", file, e.getMessage());
            }
        }
        if (config.rules == null) {
            config.rules = new HashMap<>();
        }
        if (config.defaultGamemode == null || config.defaultGamemode.isBlank()) {
            config.defaultGamemode = DEFAULT_GAMEMODE.name();
        }
        if (PvpStyle.fromId(config.pvpStyle) == null) {
            config.pvpStyle = PvpStyle.MODERN.id();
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
            LOGGER.error("Failed to write gamerules to {}: {}", file, e.getMessage());
            return false;
        }
    }

    public boolean enabled(GameRule rule) {
        return rules.getOrDefault(rule.key(), rule.defaultEnabled());
    }

    public void set(GameRule rule, boolean enabled) {
        rules.put(rule.key(), enabled);
    }

    public boolean toggle(GameRule rule) {
        boolean next = !enabled(rule);
        rules.put(rule.key(), next);
        return next;
    }

    public GameMode defaultGamemode() {
        try {
            return GameMode.valueOf(defaultGamemode);
        } catch (IllegalArgumentException e) {
            return DEFAULT_GAMEMODE;
        }
    }

    public GameMode cycleGamemode() {
        GameMode[] all = GameMode.values();
        GameMode next = all[(defaultGamemode().ordinal() + 1) % all.length];
        this.defaultGamemode = next.name();
        return next;
    }

    public PvpStyle pvpStyle() {
        PvpStyle style = PvpStyle.fromId(pvpStyle);
        return style != null ? style : PvpStyle.MODERN;
    }

    public PvpStyle cyclePvpStyle() {
        PvpStyle next = pvpStyle().next();
        this.pvpStyle = next.id();
        return next;
    }
}
