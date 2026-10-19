package com.mythicmc.sandboxmc.presence;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Combines deferred updates for exact session objects without caching any rendered content. */
final class PresenceUpdateBatch<T> implements AutoCloseable {
    static final int TAB = 1, BOARD = 2, HEADER = 4;
    private final PresenceRefreshTask task;
    private final Supplier<? extends Iterable<T>> online;
    private final Predicate<T> current;
    private final BiConsumer<T, Integer> render;
    private final Map<T, Integer> pending = new IdentityHashMap<>();
    private boolean all, closed;

    PresenceUpdateBatch(Consumer<Runnable> nextTick, Supplier<? extends Iterable<T>> online,
                        Predicate<T> current, BiConsumer<T, Integer> render) {
        this.online = online;
        this.current = current;
        this.render = render;
        this.task = new PresenceRefreshTask(nextTick, this::flush);
    }

    void requestAll() {
        synchronized (this) {
            if (closed) return;
            all = true;
        }
        task.request();
    }

    void request(T session, int updates) {
        synchronized (this) {
            if (closed) return;
            pending.merge(session, updates, (before, after) -> before | after);
        }
        task.request();
    }

    private void flush() {
        Map<T, Integer> batch;
        boolean global;
        synchronized (this) {
            if (closed) return;
            batch = new IdentityHashMap<>(pending);
            pending.clear();
            global = all;
            all = false;
        }
        if (global) {
            for (T session : online.get()) batch.merge(session, HEADER | BOARD, (a, b) -> a | b);
        }
        for (var update : batch.entrySet()) {
            if (current.test(update.getKey())) render.accept(update.getKey(), update.getValue());
        }
    }

    @Override public void close() {
        synchronized (this) {
            closed = true;
            all = false;
            pending.clear();
        }
        task.close();
    }
}
