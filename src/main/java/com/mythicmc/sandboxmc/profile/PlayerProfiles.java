package com.mythicmc.sandboxmc.profile;

import com.mythicmc.sandboxmc.util.AtomicWrite;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mythicmc.sandboxmc.security.ItemSanitizer;
import com.mythicmc.sandboxmc.plot.PlotBoundary;
import net.kyori.adventure.nbt.TagStringIO;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.AsyncPlayerConfigurationEvent;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.event.player.PlayerSpawnEvent;
import net.minestom.server.inventory.PlayerInventory;
import net.minestom.server.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Persists gamemode and full inventory per player (Minestom keeps nothing between logins). One JSON
 * file per player under data/players/profiles/<uuid>.json, read on the async configuration thread,
 * applied on first spawn on the tick (no I/O), written on disconnect and shutdown. Items are SNBT so
 * custom components round-trip exactly. save() prefers a visitor's stash from PlotBoundary; otherwise
 * the autosave and shutdown flush would persist an empty inventory over everything they own.
 */
public final class PlayerProfiles {

    private static final Logger LOGGER = LoggerFactory.getLogger(PlayerProfiles.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** A gamemode name and slot to item SNBT. */
    private static final class Profile {
        String gameMode;
        Map<String, String> items = new HashMap<>();
    }

    private final Path dir;
    // Only application runs on the entity tick.
    private record PreparedSlot(String key, int slot, ItemSanitizer.Result result, Exception failure) { }
    private record PreparedProfile(String gameMode, java.util.List<PreparedSlot> items) { }
    private final ProfileLoadQueue<PreparedProfile> pending = new ProfileLoadQueue<>();
    // Configuration players have an empty transient inventory until first spawn restores it. Each
    // UUID's replacement admission is ordered against its old session's final durable save.
    private record Admission(Player player, java.util.concurrent.CompletableFuture<Void> finalSave) {
        Admission(Player player) { this(player, new java.util.concurrent.CompletableFuture<>()); }
    }
    private final Map<UUID, Admission> admitted = new java.util.concurrent.ConcurrentHashMap<>();
    private final long previousSessionWaitNanos;
    // A successful spawn invalidates older prepared peers even if that session finishes first.
    private static final class PreparedAdmission { boolean valid = true, complete; }
    private final Map<UUID, java.util.IdentityHashMap<Player, PreparedAdmission>> preparedAdmissions = new HashMap<>();
    private PreparedAdmission stageAdmission(Player player) {
        synchronized (preparedAdmissions) {
            var token = new PreparedAdmission();
            preparedAdmissions.computeIfAbsent(player.getUuid(), ignored -> new java.util.IdentityHashMap<>())
                    .put(player, token);
            return token;
        }
    }
    private void completeAdmission(Player player, PreparedAdmission token) {
        synchronized (preparedAdmissions) {
            var peers = preparedAdmissions.get(player.getUuid());
            if (peers != null && peers.get(player) == token) token.complete = true;
        }
    }
    private boolean takeAdmission(Player player, boolean invalidatePeers) {
        synchronized (preparedAdmissions) {
            var peers = preparedAdmissions.get(player.getUuid());
            if (peers == null) return false;
            var token = peers.remove(player);
            boolean valid = token != null && token.valid && token.complete;
            if (valid && invalidatePeers) peers.values().forEach(peer -> peer.valid = false);
            if (peers.isEmpty()) preparedAdmissions.remove(player.getUuid());
            return valid;
        }
    }
    private void discardPreparation(Player player) {
        pending.discard(player);
        takeAdmission(player, false);
    }

    private final Map<UUID, AdmissionLock> admissionLocks = new HashMap<>();
    private static final class AdmissionLock {
        final java.util.concurrent.locks.ReentrantLock lock = new java.util.concurrent.locks.ReentrantLock();
        int users;
    }

    private AdmissionGuard lockAdmission(UUID uuid) {
        AdmissionLock entry;
        synchronized (admissionLocks) {
            entry = admissionLocks.computeIfAbsent(uuid, ignored -> new AdmissionLock());
            entry.users++;
        }
        entry.lock.lock();
        return new AdmissionGuard(uuid, entry);
    }

    private AdmissionGuard lockAdmissionUntil(UUID uuid, long deadline) throws InterruptedException, java.util.concurrent.TimeoutException {
        AdmissionLock entry;
        synchronized (admissionLocks) {
            entry = admissionLocks.computeIfAbsent(uuid, ignored -> new AdmissionLock());
            entry.users++;
        }
        boolean locked = false;
        try {
            locked = entry.lock.tryLock(Math.max(0, deadline - System.nanoTime()), java.util.concurrent.TimeUnit.NANOSECONDS);
            if (!locked) throw new java.util.concurrent.TimeoutException("Previous profile operation did not finish");
            return new AdmissionGuard(uuid, entry);
        } finally {
            if (!locked) synchronized (admissionLocks) {
                if (--entry.users == 0) admissionLocks.remove(uuid, entry);
            }
        }
    }

    private final class AdmissionGuard implements AutoCloseable {
        private final UUID uuid;
        private final AdmissionLock entry;
        private boolean closed;
        private AdmissionGuard(UUID uuid, AdmissionLock entry) {
            this.uuid = uuid;
            this.entry = entry;
        }
        @Override public void close() {
            if (closed) return;
            closed = true;
            entry.lock.unlock();
            synchronized (admissionLocks) {
                if (--entry.users == 0) admissionLocks.remove(uuid, entry);
            }
        }
    }

    public PlayerProfiles(Path dir) {
        this(dir, java.time.Duration.ofSeconds(30));
    }
    PlayerProfiles(Path dir, java.time.Duration previousSessionWait) {
        this.dir = dir;
        if (previousSessionWait.isNegative() || previousSessionWait.isZero())
            throw new IllegalArgumentException("Positive previous-session wait required");
        previousSessionWaitNanos = previousSessionWait.toNanos();
    }

    public void register(GlobalEventHandler events) {
        // Login (async thread): read off-tick, stash for first spawn.
        events.addListener(AsyncPlayerConfigurationEvent.class, event -> {
            Player player = event.getPlayer();
            if (!player.isOnline()) return;
            configureProfile(player);
        });
        events.addListener(PlayerSpawnEvent.class, event -> {
            if (!event.isFirstSpawn()) {
                return; // inventory and gamemode persist across in-session world switches already
            }
            Player player = event.getPlayer();
            try (var admission = lockAdmission(player.getUuid())) {
                if (!player.isOnline()) {
                    discardPreparation(player);
                    return;
                }
                Admission previous = admitted.get(player.getUuid());
                if (previous != null && previous.player() == player) {
                    discardPreparation(player);
                    return;
                }
                if (previous != null || !takeAdmission(player, true)) {
                    discardPreparation(player);
                    rejectConfiguration(player);
                    return;
                }
                PreparedProfile profile = pending.take(player);
                if (profile != null) applyPrepared(player, profile);
                if (player.isOnline()) {
                    admitted.put(player.getUuid(), new Admission(player));
                }
            }
        });
        events.addListener(PlayerDisconnectEvent.class, event -> {
            Player player = event.getPlayer();
            discardPreparation(player);
            Admission observed = admitted.get(player.getUuid());
            // A timed-out replacement must disconnect without waiting behind the old durable save.
            // Keep the guard when absent: first spawn may be publishing this exact session now.
            if (observed != null && observed.player() != player) return;
            try (var admission = lockAdmission(player.getUuid())) {
                Admission state = admitted.get(player.getUuid());
                if (state != null && state.player() == player && !state.finalSave().isDone()) {
                    try {
                        // Await the deferred writes too, even if nested in a capture.
                        AtomicWrite.async(() -> save(player, true)).join();
                        admitted.remove(player.getUuid(), state);
                        state.finalSave().complete(null);
                    } catch (RuntimeException | Error failure) {
                        // Retain the failed exact session so later reconnects cannot read stale bytes.
                        state.finalSave().completeExceptionally(failure);
                        LOGGER.error("Final profile save failed for {}", player.getUuid(), failure);
                        if (failure instanceof Error fatal) throw fatal;
                    }
                }
            }
        });
    }

    /** Disconnect won't fire for them on shutdown. */
    public void saveAllOnline(Iterable<Player> online) {
        for (Player player : online) {
            try (var admission = lockAdmission(player.getUuid())) {
                Admission state = admitted.get(player.getUuid());
                if (state != null && state.player() == player && !state.finalSave().isDone()) save(player, false);
            }
        }
    }

    /** Never wait for an old session while holding its UUID guard or on a tick thread. */
    private void configureProfile(Player player) {
        if (Thread.currentThread() instanceof net.minestom.server.thread.TickThread
                || Thread.currentThread() instanceof net.minestom.server.thread.TickSchedulerThread) {
            rejectConfiguration(player);
            return;
        }
        long deadline = System.nanoTime() + previousSessionWaitNanos;
        try {
            while (player.isOnline()) {
                Admission previous = admitted.get(player.getUuid());
                if (previous != null) {
                    if (previous.player() == player) return; // Reconfiguration must not reload or wait on itself.
                    long remaining = deadline - System.nanoTime();
                    if (remaining <= 0) throw new java.util.concurrent.TimeoutException("Previous session remains active");
                    try {
                        previous.finalSave().get(Math.min(remaining, java.util.concurrent.TimeUnit.MILLISECONDS.toNanos(100)),
                                java.util.concurrent.TimeUnit.NANOSECONDS);
                    } catch (java.util.concurrent.TimeoutException polling) {
                        continue; // Recheck connection cancellation without holding the UUID guard.
                    }
                }
                Profile profile;
                ProfileLoadQueue.Ticket<PreparedProfile> ticket;
                PreparedAdmission preparation;
                try (var guard = lockAdmissionUntil(player.getUuid(), deadline)) {
                    if (!player.isOnline()) return;
                    if (admitted.containsKey(player.getUuid())) continue;
                    preparation = stageAdmission(player);
                    ticket = pending.begin(player);
                    profile = load(player.getUuid());
                }
                PreparedProfile prepared = profile == null ? null : prepare(profile);
                pending.complete(player, ticket, player.isOnline() ? prepared : null);
                completeAdmission(player, preparation);
                if (!player.isOnline()) discardPreparation(player);
                return;
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            discardPreparation(player);
            rejectConfiguration(player);
        } catch (java.util.concurrent.ExecutionException | java.util.concurrent.TimeoutException previousFailed) {
            discardPreparation(player);
            rejectConfiguration(player);
        } catch (RuntimeException | Error failure) {
            discardPreparation(player);
            throw failure;
        }
    }

    private static void rejectConfiguration(Player player) {
        if (player.isOnline()) player.kick(net.kyori.adventure.text.Component.text(
                "Your previous Sandbox session has not finished saving. Please reconnect shortly."));
    }

    /** Preserve slot order and failures so spawn keeps the same clear/set/reject semantics. */
    private static PreparedProfile prepare(Profile profile) {
        if (profile.items == null) return new PreparedProfile(profile.gameMode, null);
        java.util.List<PreparedSlot> decoded = new java.util.ArrayList<>();
        profile.items.forEach((slotKey, snbt) -> {
            int slot = -1;
            try {
                slot = Integer.parseInt(slotKey);
                if (slot < 0 || slot >= PlayerInventory.INVENTORY_SIZE) return;
                ItemStack saved = ItemStack.fromItemNBT(TagStringIO.tagStringIO().asCompound(snbt));
                decoded.add(new PreparedSlot(slotKey, slot, ItemSanitizer.sanitize(saved), null));
            } catch (IOException | RuntimeException failure) {
                decoded.add(new PreparedSlot(slotKey, slot, null, failure));
            }
        });
        return new PreparedProfile(profile.gameMode, java.util.List.copyOf(decoded));
    }

    private void applyPrepared(Player player, PreparedProfile profile) {
        if (profile.gameMode != null) {
            try {
                player.setGameMode(GameMode.valueOf(profile.gameMode));
            } catch (IllegalArgumentException e) {
                LOGGER.warn("Unknown saved gamemode '{}' for {}", profile.gameMode, player.getUuid());
            }
        }
        PlayerInventory inventory = player.getInventory();
        inventory.clear();
        profile.items.forEach(prepared -> {
            try {
                if (prepared.failure instanceof IOException io) throw io;
                if (prepared.failure instanceof RuntimeException invalid) throw invalid;
                int slot = prepared.slot;
                if (slot < 0 || slot >= inventory.getSize()) {
                    return;
                }
                // Profiles written before CreativeItemGuard can hold smuggled items; clean on the way
                // in.
                ItemSanitizer.Result result = prepared.result;
                if (result.changed()) {
                    LOGGER.warn("Cleaned illegal saved item in slot {} for {}: stripped {}",
                            slot, player.getUuid(), result.removed());
                }
                inventory.setItemStack(slot, result.item());
            } catch (IOException | RuntimeException e) {
                LOGGER.warn("Skipping unreadable saved item in slot {} for {}", prepared.key, player.getUuid());
            }
        });
    }

    private void save(Player player, boolean strict) {
        Profile profile = new Profile();
        // A visiting player holds nothing and wears the house's guest gamemode; their real state is in
        // the visitor stash. Otherwise it is the live player.
        GameMode stashedMode = PlotBoundary.stashedGamemode(player.getUuid());
        profile.gameMode = (stashedMode == null ? player.getGameMode() : stashedMode).name();
        ItemStack[] stashedItems = PlotBoundary.stashedItems(player.getUuid());
        PlayerInventory inventory = player.getInventory();
        int size = stashedItems == null ? inventory.getSize() : Math.min(inventory.getSize(), stashedItems.length);
        for (int slot = 0; slot < size; slot++) {
            ItemStack item = stashedItems == null ? inventory.getItemStack(slot) : stashedItems[slot];
            if (item == null || item.isAir()) {
                continue;
            }
            try {
                profile.items.put(Integer.toString(slot), TagStringIO.tagStringIO().asString(item.toItemNBT()));
            } catch (IOException | RuntimeException e) {
                LOGGER.warn("Could not serialise item in slot {} for {}", slot, player.getUuid());
                if (strict) throw new IllegalStateException("Cannot capture complete final profile", e);
            }
        }
        write(player.getUuid(), profile, strict);
    }

    private Profile load(UUID player) {
        Path file = dir.resolve(player + ".json");
        if (!Files.isRegularFile(file)) {
            return null;
        }
        try {
            return GSON.fromJson(Files.readString(file), Profile.class);
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to load profile for {}: {}", player, e.getMessage());
            return null;
        }
    }

    private void write(UUID player, Profile profile, boolean strict) {
        try {
            Files.createDirectories(dir);
            AtomicWrite.writeString(dir.resolve(player + ".json"), GSON.toJson(profile));
        } catch (IOException e) {
            LOGGER.error("Failed to save profile for {}: {}", player, e.getMessage());
            if (strict) throw new java.io.UncheckedIOException("Final profile write failed", e);
        }
    }
}
