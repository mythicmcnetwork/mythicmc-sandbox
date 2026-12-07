package com.mythicmc.sandboxmc.house;

import com.mythicmc.sandboxmc.build.support.EnumQuery;
import java.util.Objects;

import net.minestom.server.entity.GameMode;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Stored choice only; enforcement is in GameRuleService. */
public final class GameRules {

    private static final GameMode DEFAULT_GAMEMODE = GameMode.ADVENTURE;

    private Map<String, Boolean> rules = new HashMap<>();
    private String defaultGamemode = DEFAULT_GAMEMODE.name();
    private String pvpStyle = PvpStyle.MODERN.id();

    private transient Path file;

    private GameRules() {
    }

    public static GameRules load(Path houseDir) {
        Path file = houseDir.resolve("gamerules.json");
        GameRules loaded = JsonFile.read(file, GameRules.class);
        GameRules config = loaded == null ? new GameRules() : loaded;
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
        return file == null || JsonFile.write(file, this, GameRules.class);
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
        return Objects.requireNonNullElse(EnumQuery.byKey(GameMode.class, defaultGamemode), DEFAULT_GAMEMODE);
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
