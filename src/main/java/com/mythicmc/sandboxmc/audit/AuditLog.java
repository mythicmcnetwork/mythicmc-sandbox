package com.mythicmc.sandboxmc.audit;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.permission.AdminMode;
import net.minestom.server.coordinate.Point;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * record() is the single write entry and tail() the menu's read. The tail is an in-memory bounded copy
 * per sandbox, lost on restart. record() is called from the tick thread: it never throws or blocks.
 */
public final class AuditLog {

    private static final Logger LOGGER = LoggerFactory.getLogger(AuditLog.class);

    public record HouseKey(UUID owner, int slot) {
        public static HouseKey of(House house) {
            return new HouseKey(house.owner(), house.slot());
        }
    }

    // Entries kept per sandbox before install() sets the configured cap.
    private static volatile int memoryPerHouse = 500;
    private static final Map<HouseKey, Deque<AuditEvent>> tails = new ConcurrentHashMap<>();

    private static volatile long lastWarn;

    private AuditLog() {
    }

    static void install(int perHouse) {
        memoryPerHouse = perHouse;
        LOGGER.info("Audit log running memory-only (tail={}/sandbox): entries are lost on restart.", perHouse);
    }

    static void shutdown() {
        tails.clear();
    }

    /**
     * Silently does nothing when the player is not in a sandbox (the log is per sandbox). If the actor
     * might have moved on, use the House overload.
     */
    public static void record(Player actor, AuditAction action, @Nullable String target,
                              @Nullable String detail) {
        record(actor, action, target, detail, null);
    }

    public static void record(Player actor, AuditAction action, @Nullable String target,
                              @Nullable String detail, @Nullable Material icon) {
        if (actor == null) {
            return;
        }
        HouseManager houses = SandboxServices.houses();
        House house = houses == null ? null : houses.byInstance(actor.getInstance());
        if (house == null) {
            return;
        }
        record(house, actor, action, target, detail, actor.getPosition(), icon);
    }

    public static void record(House house, Player actor, AuditAction action, @Nullable String target,
                              @Nullable String detail) {
        record(house, actor, action, target, detail, actor == null ? null : actor.getPosition());
    }

    public static void record(House house, Player actor, AuditAction action, @Nullable String target,
                              @Nullable String detail, @Nullable Point position) {
        record(house, actor, action, target, detail, position, null);
    }

    public static void record(House house, Player actor, AuditAction action, @Nullable String target,
                              @Nullable String detail, @Nullable Point position,
                              @Nullable Material icon) {
        if (house == null || actor == null) {
            return;
        }
        record(house.owner(), house.slot(), actor.getUuid(), actor.getUsername(),
                action, target, detail, position, icon, isStaffAction(house, actor));
    }

    /** Never throws: an audit fault must never be a fault in whatever the player was doing. */
    public static void record(UUID houseOwner, int houseSlot, UUID actor, String actorName,
                              AuditAction action, @Nullable String target, @Nullable String detail,
                              @Nullable Point position, @Nullable Material icon, boolean staff) {
        try {
            AuditEvent event = AuditEvent.now(houseOwner, houseSlot, actor, actorName, action,
                    target, detail, position, icon, staff);
            appendToTail(event);
        } catch (Throwable t) {
            warnOnce("Audit write failed (one entry lost): " + t);
        }
    }

    /** An admin working on their own plot is the owner, not staff. */
    private static boolean isStaffAction(House house, Player actor) {
        return AdminMode.isActive(actor.getUuid()) && !actor.getUuid().equals(house.owner());
    }

    private static void appendToTail(AuditEvent event) {
        int cap = memoryPerHouse;
        Deque<AuditEvent> tail = tails.computeIfAbsent(
                new HouseKey(event.houseOwner(), event.houseSlot()), k -> new ArrayDeque<>());
        synchronized (tail) {
            tail.addFirst(event);
            while (tail.size() > cap) {
                tail.removeLast();
            }
        }
    }

    /** A plain synchronous copy of the in-memory tail. */
    public static List<AuditEvent> tail(UUID houseOwner, int houseSlot, @Nullable AuditCategory filter) {
        Deque<AuditEvent> tail = tails.get(new HouseKey(houseOwner, houseSlot));
        if (tail == null) {
            return List.of();
        }
        List<AuditEvent> snapshot;
        synchronized (tail) {
            snapshot = new ArrayList<>(tail);
        }
        if (filter == null) {
            return snapshot;
        }
        return snapshot.stream().filter(e -> e.inCategory(filter)).toList();
    }

    public static List<AuditEvent> tail(House house, @Nullable AuditCategory filter) {
        return house == null ? List.of() : tail(house.owner(), house.slot(), filter);
    }

    public static int size(House house) {
        if (house == null) {
            return 0;
        }
        Deque<AuditEvent> tail = tails.get(HouseKey.of(house));
        return tail == null ? 0 : tail.size();
    }

    private static void warnOnce(String message) {
        long now = System.currentTimeMillis();
        if (now - lastWarn > 30_000L) {
            lastWarn = now;
            LOGGER.warn(message);
        }
    }
}
