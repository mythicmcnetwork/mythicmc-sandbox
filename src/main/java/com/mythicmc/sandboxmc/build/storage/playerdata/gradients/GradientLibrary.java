package com.mythicmc.sandboxmc.build.storage.playerdata.gradients;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.mythicmc.sandboxmc.build.patterns.impl.gradient.GradientPattern;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import com.mythicmc.sandboxmc.util.AtomicWrite;
import com.mythicmc.sandboxmc.text.Strings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-player saved gradients. Deleting is soft: kept with a {@code deletedAt} stamp until the
 * {@link #PURGE_AFTER} sweep on next load.
 */
public final class GradientLibrary {
    private static final Logger LOGGER = LoggerFactory.getLogger(GradientLibrary.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type STORED_TYPE = new TypeToken<HashMap<String, List<Stored>>>() {}.getType();

    public static final int LIMIT = 64;
    public static final int MAX_NAME_LENGTH = 32;

    public static final Duration PURGE_AFTER = Duration.ofDays(14);

    private static final class Stored {
        String id;
        String name;
        long createdAt;
        long deletedAt;
        String pattern;
    }

    private static final Map<UUID, Map<UUID, SavedGradient>> STORE = new ConcurrentHashMap<>();
    private static volatile Path file;
    private static final Object WRITE_LOCK = new Object();

    private GradientLibrary() {
    }

    public static void init(Path backingFile) {
        file = backingFile;
        if (backingFile == null || !Files.isRegularFile(backingFile)) {
            return;
        }

        long cutoff = System.currentTimeMillis() - PURGE_AFTER.toMillis();
        try {
            Map<String, List<Stored>> loaded = GSON.fromJson(Files.readString(backingFile), STORED_TYPE);
            if (loaded == null) {
                return;
            }
            loaded.forEach((playerKey, stored) -> {
                UUID playerId = parseUuid(playerKey);
                if (playerId == null || stored == null) {
                    return;
                }
                Map<UUID, SavedGradient> owned = STORE.computeIfAbsent(playerId, _ -> new ConcurrentHashMap<>());
                for (Stored s : stored) {
                    if (s != null && s.deletedAt > 0 && s.deletedAt < cutoff) {
                        continue;
                    }
                    SavedGradient gradient = read(playerId, s);
                    if (gradient != null) {
                        owned.put(gradient.id(), gradient);
                    }
                }
            });
        } catch (IOException | RuntimeException e) {
            AtomicWrite.failIfStrict(e);
            LOGGER.error("Failed to load gradient libraries from {}: {}", backingFile, e.getMessage());
        }
    }

    public static void saveAll() {
        Path target = file;
        if (target == null) {
            return; // in-memory only (no init)
        }

        Map<String, List<Stored>> out = new HashMap<>();
        STORE.forEach((playerId, owned) -> {
            List<Stored> stored = new ArrayList<>(owned.size());
            for (SavedGradient gradient : owned.values()) {
                Stored s = write(gradient);
                if (s != null) {
                    stored.add(s);
                }
            }
            if (!stored.isEmpty()) {
                out.put(playerId.toString(), stored);
            }
        });

        synchronized (WRITE_LOCK) {
            try {
                Path parent = target.getParent();
                if (parent != null) {
                    Files.createDirectories(parent);
                }
                AtomicWrite.writeString(target, GSON.toJson(out, STORED_TYPE));
            } catch (IOException | RuntimeException e) {
            AtomicWrite.failIfStrict(e);
                LOGGER.error("Failed to save gradient libraries to {}: {}", target, e.getMessage());
            }
        }
    }

    public static List<SavedGradient> list(UUID playerId) {
        Map<UUID, SavedGradient> owned = STORE.get(playerId);
        if (owned == null) {
            return List.of();
        }
        return owned.values().stream()
                .filter(gradient -> !gradient.isDeleted())
                .sorted(Comparator.comparingLong(SavedGradient::createdAt).reversed())
                .toList();
    }

    public static int count(UUID playerId) {
        return list(playerId).size();
    }

    public static boolean isFull(UUID playerId) {
        return count(playerId) >= LIMIT;
    }

    /** Save a copy of a gradient under a name. Returns null when the player is at {@link #LIMIT}. */
    public static SavedGradient save(UUID playerId, String name, GradientPattern pattern) {
        if (isFull(playerId)) {
            return null;
        }
        SavedGradient gradient = new SavedGradient(
                UUID.randomUUID(), trimName(name), System.currentTimeMillis(), 0,
                (GradientPattern) pattern.copy());
        STORE.computeIfAbsent(playerId, _ -> new ConcurrentHashMap<>()).put(gradient.id(), gradient);
        return gradient;
    }

    public static void delete(UUID playerId, UUID gradientId) {
        Map<UUID, SavedGradient> owned = STORE.get(playerId);
        if (owned == null) {
            return;
        }
        owned.computeIfPresent(gradientId, (_, gradient) ->
                gradient.isDeleted() ? gradient : gradient.deleted(System.currentTimeMillis()));
    }

    public static void rename(UUID playerId, UUID gradientId, String name) {
        Map<UUID, SavedGradient> owned = STORE.get(playerId);
        if (owned == null) {
            return;
        }
        owned.computeIfPresent(gradientId, (_, gradient) -> gradient.renamed(trimName(name)));
    }

    public static void overwrite(UUID playerId, UUID gradientId, GradientPattern pattern) {
        Map<UUID, SavedGradient> owned = STORE.get(playerId);
        if (owned == null) {
            return;
        }
        owned.computeIfPresent(gradientId, (_, gradient) ->
                gradient.withPattern((GradientPattern) pattern.copy()));
    }

    public static String trimName(String name) {
        String trimmed = name == null ? "" : name.strip();
        if (trimmed.isEmpty()) {
            trimmed = Strings.text("build.storage.playerdata.gradients.gradient-library.default-name");
        }
        return trimmed.length() > MAX_NAME_LENGTH ? trimmed.substring(0, MAX_NAME_LENGTH) : trimmed;
    }

    private static SavedGradient read(UUID playerId, Stored s) {
        if (s == null || s.id == null || s.pattern == null) {
            return null;
        }
        try {
            byte[] bytes = Base64.getDecoder().decode(s.pattern);
            Object decoded = MinecraftInputStream.fromBytesSneaky(bytes, GradientPattern.CODEC);
            if (!(decoded instanceof GradientPattern pattern)) {
                return null;
            }
            UUID id = parseUuid(s.id);
            if (id == null) {
                return null;
            }
            return new SavedGradient(id, trimName(s.name), s.createdAt, s.deletedAt, pattern);
        } catch (RuntimeException e) {
            AtomicWrite.failIfStrict(e);
            LOGGER.warn("Skipping unreadable saved gradient for {}: {}", playerId, e.getMessage());
            return null;
        }
    }

    private static Stored write(SavedGradient gradient) {
        try {
            Stored s = new Stored();
            s.id = gradient.id().toString();
            s.name = gradient.name();
            s.createdAt = gradient.createdAt();
            s.deletedAt = gradient.deletedAt();
            s.pattern = Base64.getEncoder().encodeToString(
                    MinecraftOutputStream.toBytesSneaky(gradient.pattern(), GradientPattern.CODEC));
            return s;
        } catch (RuntimeException e) {
            AtomicWrite.failIfStrict(e);
            LOGGER.warn("Could not serialise saved gradient {}: {}", gradient.id(), e.getMessage());
            return null;
        }
    }

    private static UUID parseUuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException | NullPointerException e) {
            AtomicWrite.failIfStrict(e);
            return null;
        }
    }
}
