package com.mythicmc.sandboxmc.house;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Entry only, not trust: grants none of the member capabilities. Invites never persist; they are revoked when the
 * guest leaves (HouseManager.onVisitorLeft). Every accessor is synchronized because canEnter reads from command and
 * click threads while /invite mutates from the tick.
 */
public final class HouseInvites {

    private final Set<UUID> invited = new LinkedHashSet<>();

    public static HouseInvites empty() {
        return new HouseInvites();
    }

    private HouseInvites() {
    }

    public synchronized List<UUID> invited() {
        return new ArrayList<>(invited);
    }

    public synchronized int size() {
        return invited.size();
    }

    public synchronized boolean contains(UUID uuid) {
        return uuid != null && invited.contains(uuid);
    }

    public synchronized boolean add(UUID uuid) {
        return uuid != null && invited.add(uuid);
    }

    public synchronized boolean remove(UUID uuid) {
        return uuid != null && invited.remove(uuid);
    }
}
