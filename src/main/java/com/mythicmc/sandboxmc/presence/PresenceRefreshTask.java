package com.mythicmc.sandboxmc.presence;

import java.util.function.Consumer;

/** Coalesces global presence changes at the next tick boundary. */
final class PresenceRefreshTask implements AutoCloseable {
    private final Consumer<Runnable> nextTick;
    private final Runnable refresh;
    private Object pending;
    private boolean closed;

    PresenceRefreshTask(Consumer<Runnable> nextTick, Runnable refresh) {
        this.nextTick = nextTick;
        this.refresh = refresh;
    }

    synchronized void request() {
        if (closed || pending != null) return;
        Object ticket = new Object();
        pending = ticket;
        try {
            nextTick.accept(() -> flush(ticket));
        } catch (RuntimeException | Error failure) {
            if (pending == ticket) pending = null;
            throw failure;
        }
    }

    private synchronized void flush(Object ticket) {
        if (closed || pending != ticket) return;
        // A change raised during rendering belongs to the following tick, not this pass.
        pending = null;
        refresh.run();
    }

    @Override
    public synchronized void close() {
        closed = true;
        pending = null;
    }
}
