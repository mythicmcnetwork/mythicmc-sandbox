package com.mythicmc.sandboxmc.engine;

/**
 * Rides a fire's data bag under {@link #KEY} when its trigger can be stopped, shared by reference across context
 * copies. The runtime reads {@link #cancelled()} once the behaviours ran, then closes it, so a cancel_event after a
 * delay fails loudly instead of doing nothing.
 */
public final class EventCancel {

    public static final String KEY = "event_cancel";

    private final String event;
    private boolean cancelled;
    private boolean open = true;

    public EventCancel(String event) {
        this.event = event;
    }

    public void cancel() {
        if (!open) {
            throw new IllegalStateException("cancel_event: the " + event + " already happened, cancel before any delay");
        }
        cancelled = true;
    }

    public boolean cancelled() {
        return cancelled;
    }

    public void close() {
        open = false;
    }
}
