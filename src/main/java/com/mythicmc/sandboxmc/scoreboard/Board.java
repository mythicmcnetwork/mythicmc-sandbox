package com.mythicmc.sandboxmc.scoreboard;

import com.mythicmc.sandboxmc.core.placeholder.Placeholders;
import com.mythicmc.sandboxmc.core.text.Text;
import net.kyori.adventure.text.Component;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.scoreboard.Sidebar;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Per-player sidebar renderer. First layer that answers wins: Build Mode override, the player's scripted layer, the sandbox's scripted layer ({@link ScriptedBoards}), then the house's saved {@link ScoreboardConfig} (pre-migration fallback).
 * Outside a house, a shared world falls back to its {@link WorldBoardSource}. Lines are stored raw and {@code %placeholders%} resolved per viewer. One {@link Sidebar} per player is reused while its line count is stable.
 */
public final class Board {

    private final Function<Instance, ScoreboardConfig> houseLookup;
    private final ScriptedBoards scripted;
    private WorldBoardSource worldSource;
    private final Map<UUID, PlayerBoard> boards = new ConcurrentHashMap<>();
    private final Map<UUID, Supplier<Override>> overrides = new ConcurrentHashMap<>();

    private record PlayerBoard(Sidebar sidebar, String key, int lineCount) {
    }

    private record Content(Component title, List<Component> lines, String key) {
    }

    /**
     * An already rendered title and lines that temporarily win over the house/world board (Build Mode's tool sidebar); cleared on exit.
     */
    public record Override(Component title, List<Component> lines) {
    }

    private static final String HIDDEN = "hidden";

    public Board(Function<Instance, ScoreboardConfig> houseLookup, ScriptedBoards scripted) {
        this.houseLookup = houseLookup;
        this.scripted = scripted;
    }

    public ScriptedBoards scripted() {
        return scripted;
    }

    public void setWorldSource(WorldBoardSource worldSource) {
        this.worldSource = worldSource;
    }

    public void add(Player player) {
        apply(player);
    }

    public void refresh(Player player) {
        apply(player);
    }

    public void refreshAll() {
        for (Player player : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
            apply(player);
        }
    }

    public void remove(Player player) {
        overrides.remove(player.getUuid());
        scripted.clearPlayer(player.getUuid());
        PlayerBoard board = boards.remove(player.getUuid());
        if (board != null) {
            board.sidebar().removeViewer(player);
        }
    }

    /**
     * Install a temporary board that wins over house/world content. The supplier is asked on every {@link #refresh} so animated content stays current.
     */
    public void setOverride(Player player, Supplier<Override> supplier) {
        overrides.put(player.getUuid(), supplier);
        apply(player);
    }

    public void clearOverride(Player player) {
        if (overrides.remove(player.getUuid()) != null) {
            apply(player);
        }
    }

    private void apply(Player player) {
        Content content = contentFor(player);
        if (HIDDEN.equals(content.key())) {
            // A hidden board is no sidebar, not an empty one: drop the viewer so the screen is clear.
            PlayerBoard hidden = boards.remove(player.getUuid());
            if (hidden != null) {
                hidden.sidebar().removeViewer(player);
            }
            return;
        }
        PlayerBoard board = boards.get(player.getUuid());
        if (board == null || !board.key().equals(content.key()) || board.lineCount() != content.lines().size()) {
            rebuild(player, content);
            return;
        }
        Sidebar sidebar = board.sidebar();
        sidebar.setTitle(content.title());
        for (int i = 0; i < content.lines().size(); i++) {
            sidebar.updateLineContent("l" + i, content.lines().get(i));
        }
    }

    private void rebuild(Player player, Content content) {
        PlayerBoard old = boards.remove(player.getUuid());
        if (old != null) {
            old.sidebar().removeViewer(player);
        }
        Sidebar sidebar = new Sidebar(content.title());
        int score = content.lines().size();
        for (int i = 0; i < content.lines().size(); i++) {
            sidebar.createLine(new Sidebar.ScoreboardLine(
                    "l" + i, content.lines().get(i), score--, Sidebar.NumberFormat.blank()));
        }
        sidebar.addViewer(player);
        boards.put(player.getUuid(), new PlayerBoard(sidebar, content.key(), content.lines().size()));
    }

    private Content contentFor(Player player) {
        // Build Mode override wins: pre-rendered Components keyed constant, so the sidebar is reused until its line count changes.
        Supplier<Override> override = overrides.get(player.getUuid());
        if (override != null) {
            Override o = override.get();
            if (o != null) {
                return new Content(o.title(), o.lines(), "build:" + player.getUuid());
            }
        }
        Instance instance = player.getInstance();
        if (instance == null) {
            return new Content(Text.color(" "), List.of(), "none");
        }
        // Scripts next: the player's own layer first, so a per-player line wins over the shared board.
        ScriptedBoards.Layer mine = scripted.player(player.getUuid(), instance.getUuid());
        if (mine != null) {
            return scriptedContent(player, mine, "player:" + player.getUuid());
        }
        ScriptedBoards.Layer shared = scripted.sandbox(instance.getUuid());
        if (shared != null) {
            return scriptedContent(player, shared, "sandbox:" + instance.getUuid());
        }
        ScoreboardConfig config = houseLookup.apply(instance);
        if (config != null) {
            List<Component> lines = config.lines().stream()
                    .map(line -> Placeholders.render(player, line))
                    .toList();
            return new Content(Text.color(config.title()), lines, "house:" + instance.getUuid());
        }
        if (worldSource != null) {
            WorldBoardSource.Info info = worldSource.resolve(instance);
            if (info != null) {
                List<Component> lines = info.lines().stream()
                        .map(line -> Placeholders.render(player, line))
                        .toList();
                return new Content(Text.color(info.title()), lines, "world:" + instance.getUuid());
            }
        }
        return new Content(Text.color(" "), List.of(), "none");
    }

    private Content scriptedContent(Player player, ScriptedBoards.Layer layer, String key) {
        if (!layer.visible()) {
            return new Content(Text.color(" "), List.of(), HIDDEN);
        }
        List<Component> lines = layer.lines().stream()
                .map(line -> Placeholders.render(player, line))
                .toList();
        return new Content(Text.color(layer.title()), lines, key);
    }
}
