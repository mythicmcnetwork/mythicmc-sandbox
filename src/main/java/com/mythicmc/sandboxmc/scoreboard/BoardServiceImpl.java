package com.mythicmc.sandboxmc.scoreboard;

import com.mythicmc.sandboxmc.engine.BoardService;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Wires the engine's {@link BoardService} to the live sidebar: each call edits the right {@link ScriptedBoards.Layer} and pushes the change to the players it affects. A {@code SANDBOX} write also reaches anyone who walks in later.
 */
public final class BoardServiceImpl implements BoardService {

    private final ScriptedBoards scripted;
    private final Board board;
    // Viewers whose sidebar a write has invalidated, drained once at end of tick. See push().
    private final Set<UUID> dirtyPlayers = ConcurrentHashMap.newKeySet();
    private final Set<UUID> dirtyInstances = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean flushQueued = new AtomicBoolean();

    public BoardServiceImpl(ScriptedBoards scripted, Board board) {
        this.scripted = scripted;
        this.board = board;
    }

    @Override
    public void setTitle(UUID player, UUID instance, Scope scope, String title) {
        edit(player, instance, scope, layer -> layer.setTitle(title));
    }

    @Override
    public void setLine(UUID player, UUID instance, Scope scope, int line, String text) {
        edit(player, instance, scope, layer -> layer.setLine(line, text));
    }

    @Override
    public void removeLine(UUID player, UUID instance, Scope scope, int line) {
        edit(player, instance, scope, layer -> layer.removeLine(line));
    }

    @Override
    public void clear(UUID player, UUID instance, Scope scope) {
        edit(player, instance, scope, ScriptedBoards.Layer::clear);
    }

    @Override
    public void setVisible(UUID player, UUID instance, Scope scope, boolean visible) {
        edit(player, instance, scope, layer -> layer.setVisible(visible));
    }

    @Override
    public void reset(UUID player, UUID instance, Scope scope) {
        if (scope == Scope.SANDBOX) {
            scripted.clearSandbox(instance);
        } else {
            scripted.clearPlayer(player);
        }
        push(player, instance, scope);
    }

    private void edit(UUID player, UUID instance, Scope scope, Consumer<ScriptedBoards.Layer> change) {
        ScriptedBoards.Layer layer = scripted.forWrite(player, instance, scope);
        if (layer == null) {
            return;
        }
        change.accept(layer);
        push(player, instance, scope);
    }

    /**
     * Marks rather than redraws: a 13-line board function is 14 actions in one fire, and a redraw per action would rebuild every viewer's sidebar (the line count changes as it fills). Coalescing to end of tick makes it one per viewer.
     */
    private void push(UUID player, UUID instance, Scope scope) {
        if (scope == Scope.SANDBOX) {
            if (instance == null) {
                return;
            }
            dirtyInstances.add(instance);
        } else {
            if (player == null) {
                return;
            }
            dirtyPlayers.add(player);
        }
        if (flushQueued.compareAndSet(false, true)) {
            MinecraftServer.getSchedulerManager().scheduleEndOfTick(this::flush);
        }
    }

    private void flush() {
        flushQueued.set(false);
        Set<UUID> instances = Set.copyOf(dirtyInstances);
        Set<UUID> players = Set.copyOf(dirtyPlayers);
        dirtyInstances.clear();
        dirtyPlayers.clear();
        if (instances.isEmpty() && players.isEmpty()) {
            return;
        }
        for (Player online : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
            Instance in = online.getInstance();
            if (players.contains(online.getUuid()) || (in != null && instances.contains(in.getUuid()))) {
                board.refresh(online);
            }
        }
    }
}
