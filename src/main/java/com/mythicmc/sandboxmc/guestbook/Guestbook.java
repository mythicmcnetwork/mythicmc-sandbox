package com.mythicmc.sandboxmc.guestbook;

import com.mythicmc.sandboxmc.util.AtomicWrite;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * One house's visitor log: one {@link GuestVisit} per visitor in {@code guestbook.json}. Visits are recorded in memory on the tick and written when the house saves; the caller filters out the owner.
 */
public final class Guestbook {

    private static final Logger LOGGER = LoggerFactory.getLogger(Guestbook.class);
    private static final Gson GSON = new Gson();
    private static final Type LIST_TYPE = new TypeToken<List<GuestVisit>>() {}.getType();

    private final List<GuestVisit> visits;
    private final Path file;

    private Guestbook(List<GuestVisit> visits, Path file) {
        this.visits = visits;
        this.file = file;
    }

    public static Guestbook load(Path houseDir) {
        Path file = houseDir.resolve("guestbook.json");
        List<GuestVisit> visits = new ArrayList<>();
        if (Files.exists(file)) {
            try {
                List<GuestVisit> loaded = GSON.fromJson(Files.readString(file), LIST_TYPE);
                if (loaded != null) {
                    loaded.removeIf(v -> v == null || v.uuid() == null);
                    visits = loaded;
                }
            } catch (IOException | RuntimeException e) {
                LOGGER.warn("Failed to read guestbook from {}: {}", file, e.getMessage());
            }
        }
        return new Guestbook(visits, file);
    }

    /**
     * Refreshes a repeat visitor's record. In memory only; {@link #save} persists. Returns true only for a brand-new distinct visitor, which is how the stars loop pays the owner once per new guest.
     */
    public synchronized boolean recordVisit(UUID player, String name) {
        String id = player.toString();
        long now = System.currentTimeMillis();
        for (GuestVisit visit : visits) {
            if (id.equals(visit.uuid())) {
                visit.touch(name, now);
                return false;
            }
        }
        visits.add(new GuestVisit(id, name, now));
        return true;
    }

    public synchronized int size() {
        return visits.size();
    }

    /** Every visitor, most-recent first - the order the guestbook GUI shows them in. */
    public synchronized List<GuestVisit> recent() {
        List<GuestVisit> copy = new ArrayList<>(visits);
        copy.sort(Comparator.comparingLong(GuestVisit::lastVisit).reversed());
        return copy;
    }

    public synchronized GuestVisit find(UUID player) {
        if (player == null) {
            return null;
        }
        String id = player.toString();
        for (GuestVisit visit : visits) {
            if (id.equals(visit.uuid())) {
                return visit;
            }
        }
        return null;
    }

    public synchronized boolean save() {
        try {
            Files.createDirectories(file.getParent());
            AtomicWrite.writeString(file, GSON.toJson(visits, LIST_TYPE));
            return true;
        } catch (IOException e) {
            LOGGER.error("Failed to write guestbook to {}: {}", file, e.getMessage());
            return false;
        }
    }
}
