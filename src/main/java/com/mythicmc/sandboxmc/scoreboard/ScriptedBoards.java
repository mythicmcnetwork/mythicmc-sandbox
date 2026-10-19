package com.mythicmc.sandboxmc.scoreboard;

import com.mythicmc.sandboxmc.engine.BoardService.Scope;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Board state engine actions write, in memory under the Build Mode override: a per-sandbox layer and a per-player layer on top. Not persisted, since the board function reruns on every entry. A player's layer carries its instance, so leaving the sandbox drops it.
 */
public final class ScriptedBoards {

    /**
     * One script-written board. Methods are synchronized: actions can land across ticks while the sidebar is drawn, and an unlocked read shows up as an occasional missing line.
     */
    public static final class Layer {

        private String title;
        private final List<String> lines = new ArrayList<>();
        private boolean visible = true;

        private Layer(String title, List<String> lines) {
            this.title = title == null ? "" : title;
            if (lines != null) {
                this.lines.addAll(lines);
            }
        }

        public synchronized String title() {
            return title;
        }

        public synchronized void setTitle(String title) {
            this.title = title == null ? "" : title;
        }

        public synchronized List<String> lines() {
            return List.copyOf(lines);
        }

        public synchronized boolean visible() {
            return visible;
        }

        public synchronized void setVisible(boolean visible) {
            this.visible = visible;
        }

        /**
         * Set a 1-based line, padding blanks up to it. Lines past {@link ScoreboardConfig#MAX_LINES} are dropped.
         */
        public synchronized void setLine(int line, String text) {
            if (line < 1 || line > ScoreboardConfig.MAX_LINES) {
                return;
            }
            while (lines.size() < line) {
                lines.add("");
            }
            lines.set(line - 1, text == null ? "" : text);
        }

        public synchronized void removeLine(int line) {
            if (line >= 1 && line <= lines.size()) {
                lines.remove(line - 1);
            }
        }

        public synchronized void clear() {
            lines.clear();
        }
    }

    private record Scoped(UUID instance, Layer layer) {
    }

    private final Map<UUID, Scoped> perPlayer = new ConcurrentHashMap<>();
    private final Map<UUID, Layer> perSandbox = new ConcurrentHashMap<>();

    public Layer player(UUID player, UUID instance) {
        if (player == null || instance == null) {
            return null;
        }
        Scoped scoped = perPlayer.get(player);
        if (scoped == null) {
            return null;
        }
        if (!scoped.instance().equals(instance)) {
            // Walked into another world: the layer can never apply again, drop it now.
            perPlayer.remove(player, scoped);
            return null;
        }
        return scoped.layer();
    }

    public Layer sandbox(UUID instance) {
        return instance == null ? null : perSandbox.get(instance);
    }

    /**
     * Created if absent; a fresh layer copies the sandbox board so a one-line change keeps the rest underneath.
     */
    public Layer playerOrCreate(UUID player, UUID instance) {
        Layer existing = player(player, instance);
        if (existing != null) {
            return existing;
        }
        Layer base = sandbox(instance);
        Layer layer = base == null ? new Layer("", List.of()) : new Layer(base.title(), base.lines());
        perPlayer.put(player, new Scoped(instance, layer));
        return layer;
    }

    /**
     * Created empty, not seeded from the saved board: the board function sets every line it wants.
     */
    public Layer sandboxOrCreate(UUID instance) {
        return perSandbox.computeIfAbsent(instance, id -> new Layer("", List.of()));
    }

    public Layer forWrite(UUID player, UUID instance, Scope scope) {
        if (instance == null) {
            return null;
        }
        if (scope == Scope.SANDBOX) {
            return sandboxOrCreate(instance);
        }
        return player == null ? null : playerOrCreate(player, instance);
    }

    public void clearPlayer(UUID player) {
        if (player != null) {
            perPlayer.remove(player);
        }
    }

    public void clearSandbox(UUID instance) {
        if (instance != null) {
            perSandbox.remove(instance);
        }
    }
}
