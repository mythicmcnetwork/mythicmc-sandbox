package com.mythicmc.sandboxmc.profile;

import java.util.IdentityHashMap;
import java.util.Map;

final class ProfileLoadQueue<T> {
    static final class Ticket<T> { private T value; }
    private final Map<Object, Ticket<T>> pending = new IdentityHashMap<>();

    synchronized Ticket<T> begin(Object session) {
        Ticket<T> ticket = new Ticket<>();
        pending.put(session, ticket);
        return ticket;
    }

    synchronized void complete(Object session, Ticket<T> ticket, T value) {
        if (pending.get(session) != ticket) return;
        if (value == null) pending.remove(session);
        else ticket.value = value;
    }

    synchronized T take(Object session) {
        Ticket<T> ticket = pending.remove(session);
        return ticket == null ? null : ticket.value;
    }

    synchronized void discard(Object session) { pending.remove(session); }
}
