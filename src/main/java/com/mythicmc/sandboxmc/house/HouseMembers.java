package com.mythicmc.sandboxmc.house;

import com.google.gson.Gson;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.MemberRole;
import com.mythicmc.sandboxmc.util.AtomicWrite;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Roles are stored by MemberRole#name() so a reordered enum never corrupts a file; an unknown id reads as DEFAULT.
 * Legacy per-capability grant lists are migrated on load by MemberRole#fromLegacy and dropped on the next save.
 * Accessors are synchronized because Access#can reads from event and command threads while the members menu mutates
 * from the tick.
 */
public final class HouseMembers {

    private static final Logger LOGGER = LoggerFactory.getLogger(HouseMembers.class);
    private static final Gson GSON = new Gson();

    // member uuid -> role enum name; LinkedHashMap keeps the owner's add order.
    private Map<String, String> roles = new LinkedHashMap<>();

    // Pre-roles form (uuid -> capability names): read once on load, migrated into roles, never written.
    private Map<String, List<String>> grants = new LinkedHashMap<>();

    private transient Path file;

    private HouseMembers() {
    }

    public static HouseMembers load(Path houseDir) {
        Path file = houseDir.resolve("members.json");
        HouseMembers members = new HouseMembers();
        if (Files.exists(file)) {
            try {
                HouseMembers loaded = GSON.fromJson(Files.readString(file), HouseMembers.class);
                if (loaded != null) {
                    members = loaded;
                }
            } catch (IOException | RuntimeException e) {
                LOGGER.warn("Failed to read members from {}: {}", file, e.getMessage());
            }
        }
        // Gson leaves a field absent from the JSON as null, so both maps need a floor before use.
        if (members.roles == null) {
            members.roles = new LinkedHashMap<>();
        }
        if (members.grants == null) {
            members.grants = new LinkedHashMap<>();
        }
        members.migrateLegacyGrants(file);
        members.file = file;
        return members;
    }

    /**
     * Grants are walked first so the original add order survives, and an entry that already has a role wins (a file
     * from a newer build then rolled back keeps its role).
     */
    private void migrateLegacyGrants(Path file) {
        if (grants.isEmpty()) {
            return;
        }
        Map<String, String> merged = new LinkedHashMap<>();
        int migrated = 0;
        for (Map.Entry<String, List<String>> entry : grants.entrySet()) {
            String existing = roles.get(entry.getKey());
            if (existing != null) {
                merged.put(entry.getKey(), existing);
                continue;
            }
            merged.put(entry.getKey(), MemberRole.fromLegacy(capabilities(entry.getValue())).name());
            migrated++;
        }
        for (Map.Entry<String, String> entry : roles.entrySet()) {
            merged.putIfAbsent(entry.getKey(), entry.getValue());
        }
        roles = merged;
        grants = new LinkedHashMap<>();
        if (migrated > 0) {
            LOGGER.info("Migrated {} member(s) from per-capability grants to roles in {}", migrated, file);
        }
    }

    public synchronized boolean save() {
        if (file == null) {
            return true;
        }
        try {
            Files.createDirectories(file.getParent());
            AtomicWrite.writeString(file, GSON.toJson(this));
            return true;
        } catch (IOException e) {
            LOGGER.error("Failed to write members to {}: {}", file, e.getMessage());
            return false;
        }
    }

    public synchronized List<UUID> members() {
        List<UUID> out = new ArrayList<>(roles.size());
        for (String key : roles.keySet()) {
            UUID uuid = parse(key);
            if (uuid != null) {
                out.add(uuid);
            }
        }
        return out;
    }

    public synchronized int size() {
        return roles.size();
    }

    public synchronized boolean isMember(UUID uuid) {
        return uuid != null && roles.containsKey(uuid.toString());
    }

    public synchronized void add(UUID uuid) {
        if (uuid != null) {
            roles.putIfAbsent(uuid.toString(), MemberRole.DEFAULT.name());
        }
    }

    public synchronized void remove(UUID uuid) {
        if (uuid != null) {
            roles.remove(uuid.toString());
        }
    }

    public synchronized MemberRole role(UUID uuid) {
        if (uuid == null) {
            return null;
        }
        String stored = roles.get(uuid.toString());
        return stored == null ? null : MemberRole.parse(stored);
    }

    /** Null is ignored, not a removal: dropping a member is remove(). */
    public synchronized void setRole(UUID uuid, MemberRole role) {
        if (uuid == null || role == null) {
            return;
        }
        roles.put(uuid.toString(), role.name());
    }

    public synchronized EnumSet<Capability> granted(UUID uuid) {
        // Built by hand: a role's set is an unmodifiable wrapper, not an EnumSet, and EnumSet.copyOf throws on an
        // empty one (GUEST).
        EnumSet<Capability> out = EnumSet.noneOf(Capability.class);
        MemberRole role = role(uuid);
        if (role != null) {
            out.addAll(role.capabilities());
        }
        return out;
    }

    public synchronized boolean has(UUID uuid, Capability capability) {
        if (capability == null || !capability.grantable()) {
            return false;
        }
        MemberRole role = role(uuid);
        return role != null && role.includes(capability);
    }

    private static EnumSet<Capability> capabilities(List<String> names) {
        EnumSet<Capability> out = EnumSet.noneOf(Capability.class);
        if (names == null) {
            return out;
        }
        for (String name : names) {
            Capability capability = capability(name);
            if (capability != null && capability.grantable()) {
                out.add(capability);
            }
        }
        return out;
    }

    private static Capability capability(String name) {
        try {
            return Capability.valueOf(name);
        } catch (IllegalArgumentException | NullPointerException e) {
            return null;
        }
    }

    private static UUID parse(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException | NullPointerException e) {
            return null;
        }
    }
}
