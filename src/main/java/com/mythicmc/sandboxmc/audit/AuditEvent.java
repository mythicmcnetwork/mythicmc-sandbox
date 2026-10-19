package com.mythicmc.sandboxmc.audit;

import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.coordinate.Point;
import net.minestom.server.item.Material;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.UUID;

/**
 * Flat on purpose: only strings and numbers, presentation is derived from the AuditAction at render
 * time. at is epoch millis taken at the write site, not at the flush; id is 0 until flushed; icon
 * (nullable) overrides the action's icon; staff is true when staff acted in admin mode in a sandbox
 * they do not own.
 */
public record AuditEvent(
        long id,
        long at,
        UUID houseOwner,
        int houseSlot,
        UUID actor,
        String actorName,
        AuditAction action,
        @Nullable String target,
        @Nullable String detail,
        @Nullable Point position,
        @Nullable Material icon,
        boolean staff) {

    /** Longer values are truncated on write. */
    public static final int MAX_TEXT = 200;

    public AuditEvent {
        Objects.requireNonNull(houseOwner, "houseOwner");
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(action, "action");
        actorName = (actorName == null || actorName.isBlank())
                ? Strings.text("audit.audit-event.unknown-actor") : actorName;
        target = clip(target);
        detail = clip(detail);
    }

    public static AuditEvent now(UUID houseOwner, int houseSlot, UUID actor, String actorName,
                                 AuditAction action, @Nullable String target, @Nullable String detail,
                                 @Nullable Point position, @Nullable Material icon, boolean staff) {
        return new AuditEvent(0L, System.currentTimeMillis(), houseOwner, houseSlot, actor, actorName,
                action, target, detail, position, icon, staff);
    }

    public Material displayIcon() {
        return icon != null ? icon : action.icon();
    }

    public AuditCategory category() {
        return action.category();
    }

    /**
     * A null filter means everything. STAFF also keeps rows taken in admin mode, not just staff
     * actions.
     */
    public boolean inCategory(@Nullable AuditCategory filter) {
        if (filter == null) {
            return true;
        }
        if (filter == AuditCategory.STAFF) {
            return staff || action.category() == AuditCategory.STAFF;
        }
        return action.category() == filter;
    }

    @Nullable
    private static String clip(@Nullable String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.strip();
        if (trimmed.isEmpty()) {
            return null;
        }
        return trimmed.length() <= MAX_TEXT ? trimmed : trimmed.substring(0, MAX_TEXT - 1) + "…";
    }
}
