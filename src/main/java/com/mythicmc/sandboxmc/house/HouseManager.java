package com.mythicmc.sandboxmc.house;

import com.mythicmc.sandboxmc.core.config.Env;
import com.mythicmc.sandboxmc.core.instance.Instances;
import com.mythicmc.sandboxmc.scoreboard.ScoreboardConfig;
import com.mythicmc.sandboxmc.util.Saves;
import com.mythicmc.sandboxmc.util.HouseDataArchive;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.Instance;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class HouseManager {

    private static final Logger LOGGER = LoggerFactory.getLogger(HouseManager.class);
    public static final int MAX_SLOTS = 5;

    /** Long enough that a relog never trips it; reloading costs a Polar read and a full chunk send. */
    private static final Duration EVICT_AFTER =
            Duration.ofSeconds(Env.getInt("SANDBOX_HOUSE_IDLE_SECONDS", 300));

    private static final Duration EVICT_SWEEP =
            Duration.ofSeconds(Env.getInt("SANDBOX_HOUSE_IDLE_SWEEP_SECONDS", 30));

    /**
     * Deleting moves the slot dir out of the numbered names (1..5) every scan looks for, so it vanishes from the
     * picker, browser and review queue without any of them learning a rule.
     */
    private static final String ARCHIVE_DIR = "deleted";

    private static final Duration KEEP_DELETED =
            Duration.ofDays(Env.getInt("SANDBOX_DELETED_KEEP_DAYS", 30));

    private static final Duration PURGE_SWEEP =
            Duration.ofHours(Env.getInt("SANDBOX_DELETED_PURGE_HOURS", 12));

    private final Path root;
    private final Map<String, House> loaded = new ConcurrentHashMap<>();
    private final Map<String, Long> preparedUntil = new ConcurrentHashMap<>();
    private final Map<String, Integer> activePreparations = new ConcurrentHashMap<>();
    private final Map<UUID, House> byInstance = new ConcurrentHashMap<>();
    private final Map<String, Long> emptySince = new ConcurrentHashMap<>();
    // Houses whose eviction has begun; getOrCreate calls it off, which is why both sides go through loaded.compute.
    private final java.util.Set<String> evicting = ConcurrentHashMap.newKeySet();
    // Fired once on first load so Main can register the house's stat placeholder families before leaderboard
    // holograms render.
    private volatile java.util.function.Consumer<House> onHouseLoaded = h -> {
    };

    // Cached /browse listing: the scan is a whole-directory walk, so every call within CACHE_TTL_MS reuses it.
    // Invalidated when discovery-relevant state changes (public/private, donated stars, featured).
    private static final long CACHE_TTL_MS = 30_000;
    private volatile List<PublicListing> browseCache;
    private volatile long browseCacheAt;

    private final HouseDataArchive houseData = new HouseDataArchive();
    private final java.util.Set<String> deleting = ConcurrentHashMap.newKeySet();
    private final Map<String, AtomicBoolean> dataLifetimes = new ConcurrentHashMap<>();

    public void registerDataStore(HouseDataArchive.Store store) {
        registerDataStore(store, key -> { });
    }

    public void registerDataStore(HouseDataArchive.Store store, java.util.function.Consumer<String> onArchived) {
        houseData.register(store, onArchived);
    }

    void trackDataLifetime(House house) {
        house.dataLifetime(dataLifetimes.computeIfAbsent(key(house.owner(), house.slot()), ignored -> new AtomicBoolean(true)));
    }

    public HouseManager(Path root) {
        this.root = root;
    }

    public void onHouseLoaded(java.util.function.Consumer<House> hook) {
        this.onHouseLoaded = hook != null ? hook : h -> {
        };
    }

    public static boolean isValidSlot(int slot) {
        return slot >= 1 && slot <= MAX_SLOTS;
    }

    /** Pins the house against eviction while it loads, then for a 60s grace so the joining player arrives first. */
    public PreparedHouse prepareForJoin(UUID owner, int slot) {
        return prepareForJoin(owner, slot, () -> true);
    }
    public PreparedHouse prepareForJoin(UUID owner, int slot, java.util.function.BooleanSupplier demand) {
        if (!isValidSlot(slot)) throw new IllegalArgumentException("Invalid slot");
        String key = key(owner, slot);
        activePreparations.merge(key, 1, Integer::sum);
        try { return new PreparedHouse(key, getOrCreate(owner, slot, demand)); }
        catch (RuntimeException failure) { releasePreparation(key); throw failure; }
    }

    public final class PreparedHouse implements AutoCloseable {
        private final String key;
        private final House house;
        private final AtomicBoolean closed = new AtomicBoolean();
        private PreparedHouse(String key, House house) { this.key = key; this.house = house; }
        public House house() { return house; }
        @Override public void close() { if (closed.compareAndSet(false,true)) releasePreparation(key); }
    }
    private void releasePreparation(String key) {
        // Publish grace before removing the active pin; eviction never sees an unprotected gap.
        if (loaded.containsKey(key)) preparedUntil.put(key, System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(60));
        activePreparations.computeIfPresent(key, (ignored, count) -> count == 1 ? null : count - 1);
    }
    private boolean prepared(String key) {
        if (activePreparations.containsKey(key)) return true;
        Long until = preparedUntil.get(key);
        if (until == null) return false;
        if (until - System.nanoTime() > 0) return true;
        preparedUntil.remove(key, until); return false;
    }

    public House getOrCreate(UUID owner, int slot) {
        return getOrCreate(owner, slot, () -> true);
    }
    /** Demand cancels queued creation only; an admitted creator always settles its started work. */
    public House getOrCreate(UUID owner, int slot, java.util.function.BooleanSupplier demand) {
        java.util.Objects.requireNonNull(demand);
        if (!isValidSlot(slot)) {
            throw new IllegalArgumentException("slot must be 1.." + MAX_SLOTS);
        }
        // compute, not computeIfAbsent: calling off a pending eviction must happen under the same bin lock the sweep
        // commits under, or the player lands in a world that is being unregistered.
        return loaded.compute(key(owner, slot), (k, current) -> {
            if (deleting.contains(k)) throw new IllegalStateException("Sandbox is being deleted");
            Path dir = root.resolve(owner.toString()).resolve(Integer.toString(slot));
            evicting.remove(k);
            emptySince.remove(k);
            if (current != null) {
                return current;
            }
            // Wait before file creation or instance registration. A cancelled requester has no work to undo.
            try (var admission = com.mythicmc.sandboxmc.house.storage.HouseChunkStreaming.acquireCold(demand)) {
                try {
                    Files.createDirectories(dir);
                } catch (IOException e) {
                    throw new UncheckedIOException("Could not create house dir " + dir, e);
                }
                LOGGER.info("Loading house {}/{} from {}", owner, slot, dir);
                House house = null;
                try {
                    house = House.create(owner, slot, dir, admission);
                    trackDataLifetime(house);
                    byInstance.put(house.instance().getUuid(), house);
                    onHouseLoaded.accept(house);
                    return house;
                } catch (RuntimeException failure) {
                    if (house != null) {
                        byInstance.remove(house.instance().getUuid());
                        // No player received this handle. Keep files but release the failed empty instance.
                        MinecraftServer.getInstanceManager().unregisterInstance(house.instance());
                    }
                    throw failure;
                }
            }
        });
    }
    /** The saved member list of a sandbox, read from disk without loading it. Reading touches disk, call off-tick. */
    public HouseMembers storedMembers(UUID owner, int slot) {
        if (!isValidSlot(slot)) {
            throw new IllegalArgumentException("slot must be 1.." + MAX_SLOTS);
        }
        return HouseMembers.load(root.resolve(owner.toString()).resolve(Integer.toString(slot)));
    }

    public int pendingPreparations() {
        return activePreparations.values().stream().mapToInt(Integer::intValue).sum();
    }

    /**
     * Without this a loaded house stays loaded until the process dies, and Minestom ticks every registered instance
     * whether or not a player is there.
     */
    public void startIdleEviction() {
        MinecraftServer.getSchedulerManager()
                .buildTask(this::sweepIdle)
                .delay(EVICT_SWEEP)
                .repeat(EVICT_SWEEP)
                .schedule();
        LOGGER.info("Idle house eviction on: a house empty for {} is saved and unloaded.", EVICT_AFTER);
    }

    private void sweepIdle() {
        long now = System.currentTimeMillis();
        for (Map.Entry<String, House> entry : loaded.entrySet()) {
            String key = entry.getKey();
            House house = entry.getValue();
            try {
                if (prepared(key) || evicting.contains(key) || !house.dataActive()) {
                    continue;
                }
                if (!house.instance().getPlayers().isEmpty()) {
                    emptySince.remove(key);
                    continue;
                }
                if (hasPendingJobs(house)) {
                    continue; // a build job still writing here; evict once it finishes
                }
                Long since = emptySince.putIfAbsent(key, now);
                if (since == null || now - since < EVICT_AFTER.toMillis()) {
                    continue;
                }
                beginEviction(key, house);
            } catch (RuntimeException e) {
                LOGGER.warn("Idle sweep failed for house {}; it stays loaded.", key, e);
            }
        }
    }

    /**
     * Save first, then re-check emptiness: unloading releases the chunks and a Polar write is slow enough for someone
     * to walk back in.
     */
    private void beginEviction(String key, House house) {
        if (!evicting.add(key)) {
            return;
        }
        LOGGER.info("House {} has been empty for {}; saving and unloading it.", key, EVICT_AFTER);
        house.autosave().whenComplete((ignored, error) -> {
            if (error != null) {
                LOGGER.warn("Final save of house {} failed; keeping it loaded.", key, error);
                evicting.remove(key);
                emptySince.remove(key);
                return;
            }
            // The save completes on a chunk worker; the rest is tick-thread work.
            MinecraftServer.getSchedulerManager().scheduleNextTick(() -> commitEviction(key, house));
        });
    }

    private void commitEviction(String key, House house) {
        boolean[] committed = {false};
        loaded.compute(key, (k, current) -> {
            // Anything that happened while the save ran wins: a getOrCreate cleared the evicting mark, or somebody is
            // standing in it again.
            if (current != house || prepared(k) || !house.dataActive() || !evicting.contains(k)
                    || !house.instance().getPlayers().isEmpty() || hasPendingJobs(house)) {
                return current;
            }
            committed[0] = true;
            return null;
        });
        if (!committed[0]) {
            LOGGER.info("House {} was claimed again while saving; leaving it loaded.", key);
            evicting.remove(key);
            emptySince.remove(key);
            return;
        }
        byInstance.remove(house.instance().getUuid());
        emptySince.remove(key);
        cancelJobs(house);
        // Instances.unload evacuates stragglers, waits for the transfer (unregistering under a player throws),
        // despawns the NPCs and holograms unregisterInstance leaves behind, then releases the chunks.
        Instances.unload(house.instance(), () -> {
            evicting.remove(key);
            LOGGER.info("House {} unloaded.", key);
        });
    }

    private static boolean hasPendingJobs(House house) {
        return house.instance() instanceof com.mythicmc.sandboxmc.build.CreativeInstance creative
                && creative.hasPendingJobs();
    }

    /** Before any unload: a job on an unloaded instance never ticks, so BlocksJobQueue.ACTIVE never drops. */
    private static void cancelJobs(House house) {
        if (house.instance() instanceof com.mythicmc.sandboxmc.build.CreativeInstance creative) {
            creative.cancelJobs();
        }
    }

    /**
     * Soft delete: save, unload, then move the slot dir to <owner>/deleted/<slot>-<millis>; startDeletedPurge removes
     * it after KEEP_DELETED. Saved first so the archive is not stale. The archive is a staff-side backstop,
     * deliberately NOT offered to players (the menu says deleting is final); do not put it on a tile. The caller must
     * have checked nobody is inside; stragglers are evacuated by Instances#unload. onDone runs on the tick with
     * whether the archive happened, so the caller can report failure.
     */
    public void delete(UUID owner, int slot, java.util.function.Consumer<Boolean> onDone) {
        java.util.function.Consumer<Boolean> done = onDone != null ? onDone : ok -> {
        };
        if (owner == null || !isValidSlot(slot)) {
            done.accept(false);
            return;
        }
        Path dir = root.resolve(owner.toString()).resolve(Integer.toString(slot));
        if (!Files.isDirectory(dir)) {
            done.accept(false);
            return;
        }
        String key = key(owner, slot);
        // Take it out of the map and mark it evicting in one critical section so getOrCreate cannot hand out a house
        // whose files are about to move, and the idle sweep skips it.
        House[] held = {null};
        boolean[] acquired = {false};
        loaded.compute(key, (k, current) -> {
            if (!deleting.add(k)) return current;
            acquired[0] = true;
            held[0] = current;
            evicting.add(k);
            emptySince.remove(k);
            return null;
        });
        if (!acquired[0]) {
            done.accept(false);
            return;
        }
        House live = held[0];
        if (live == null) {
            evicting.remove(key);
            done.accept(archive(owner, slot, dir));
            return;
        }
        byInstance.remove(live.instance().getUuid());
        LOGGER.info("Deleting house {}; saving it into the archive first.", key);
        live.autosave().whenComplete((ignored, error) -> {
            if (error != null) {
                // A failed save costs the last unsaved minutes, not the delete.
                LOGGER.warn("Final save of deleted house {} failed; archiving what is on disk.", key, error);
            }
            // The save completes on a chunk worker; unloading and the move are tick-thread work.
            MinecraftServer.getSchedulerManager().scheduleNextTick(() -> {
                cancelJobs(live);
                Instances.unload(live.instance(), () -> {
                    evicting.remove(key);
                    done.accept(archive(owner, slot, dir));
                });
            });
        });
    }

    private boolean archive(UUID owner, int slot, Path dir) {
        Path target = root.resolve(owner.toString()).resolve(ARCHIVE_DIR)
                .resolve(slot + "-" + System.currentTimeMillis());
        try {
            String key = key(owner, slot);
            houseData.archive(com.mythicmc.sandboxmc.util.HouseJsonStore.key(owner, slot), dir, target, () -> {
                AtomicBoolean lifetime = dataLifetimes.remove(key);
                if (lifetime != null) lifetime.set(false);
            });
            deleting.remove(key);
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to archive sandbox {}/{}", owner, slot, e);
            if (e.getSuppressed().length == 0) deleting.remove(key(owner, slot));
            return false;
        }
        LOGGER.info("Sandbox {}/{} archived to {}", owner, slot, target);
        // A deleted sandbox may have been published; drop the browse cache.
        invalidateBrowseCache();
        return true;
    }

    public void startDeletedPurge() {
        MinecraftServer.getSchedulerManager()
                .buildTask(() -> java.util.concurrent.CompletableFuture.runAsync(this::purgeDeleted))
                .delay(Duration.ofMinutes(5))
                .repeat(PURGE_SWEEP)
                .schedule();
        LOGGER.info("Deleted-sandbox purge on: an archived sandbox is removed for good after {}.", KEEP_DELETED);
    }

    /** Disk-bound: never call this on the tick. */
    void purgeDeleted() {
        if (!Files.isDirectory(root)) {
            return;
        }
        long cutoff = System.currentTimeMillis() - KEEP_DELETED.toMillis();
        try (java.util.stream.Stream<Path> ownerDirs = Files.list(root)) {
            ownerDirs.forEach(ownerDir -> {
                if (parseUuid(ownerDir.getFileName().toString()) == null) {
                    return;
                }
                Path archive = ownerDir.resolve(ARCHIVE_DIR);
                if (!Files.isDirectory(archive)) {
                    return;
                }
                try (java.util.stream.Stream<Path> entries = Files.list(archive)) {
                    entries.filter(entry -> deletedAt(entry) < cutoff).forEach(HouseManager::removeTree);
                } catch (IOException e) {
                    LOGGER.warn("Failed to read the archive at {}: {}", archive, e.getMessage());
                }
            });
        } catch (IOException e) {
            LOGGER.warn("Failed to scan for archived sandboxes: {}", e.getMessage());
        }
    }

    /**
     * Read from the name, not file times, which a backup or restore rewrites. An unreadable name counts as just now
     * and is kept.
     */
    private static long deletedAt(Path archived) {
        String name = archived.getFileName().toString();
        int dash = name.indexOf('-');
        if (dash >= 0) {
            try {
                return Long.parseLong(name.substring(dash + 1));
            } catch (NumberFormatException e) {
                // fall through: an unrecognised name keeps its plot rather than losing it
            }
        }
        return System.currentTimeMillis();
    }

    private static void removeTree(Path dir) {
        try (java.util.stream.Stream<Path> tree = Files.walk(dir)) {
            List<Path> deepestFirst = tree.sorted(java.util.Comparator.reverseOrder()).toList();
            for (Path path : deepestFirst) {
                Files.deleteIfExists(path);
            }
            LOGGER.info("Purged archived sandbox {}", dir);
        } catch (IOException e) {
            LOGGER.warn("Failed to purge archived sandbox {}: {}", dir, e.getMessage());
        }
    }

    public House byInstance(Instance instance) {
        return instance == null ? null : byInstance.get(instance.getUuid());
    }

    public House loadedHouse(UUID owner, int slot) {
        return loaded.get(key(owner, slot));
    }

    public ScoreboardConfig scoreboardFor(Instance instance) {
        House house = byInstance(instance);
        return house == null ? null : house.scoreboard();
    }

    /**
     * Read from disk so offline players' plots list without creating worlds; a loaded house uses live settings so an
     * unsaved rename shows.
     */
    public List<HouseSummary> listHouses(UUID owner) {
        List<HouseSummary> result = new ArrayList<>();
        Path ownerDir = root.resolve(owner.toString());
        if (!Files.isDirectory(ownerDir)) {
            return result;
        }
        for (int slot = 1; slot <= MAX_SLOTS; slot++) {
            Path dir = ownerDir.resolve(Integer.toString(slot));
            if (!Files.isDirectory(dir)) {
                continue;
            }
            House live = loaded.get(key(owner, slot));
            HouseSettings settings = live != null ? live.settings() : HouseSettings.load(dir, slot);
            result.add(new HouseSummary(slot, settings.name(), settings.icon(), settings.publish()));
        }
        return result;
    }

    /**
     * Order: owner and staff (adminBypass), a live /invite, a member, else only a PUBLISHED sandbox admits a
     * stranger. A live house uses its in-memory sidecars, an offline one reads disk. Shared
     * by the visit picker's tile state and click handler so they never disagree.
     */
    public boolean canEnter(UUID owner, int slot, UUID viewer, boolean adminBypass) {
        if (owner == null || viewer == null) {
            return false;
        }
        if (owner.equals(viewer) || adminBypass) {
            return true;
        }
        Path dir = root.resolve(owner.toString()).resolve(Integer.toString(slot));
        House live = loaded.get(key(owner, slot));
        // An invite only exists on a loaded sandbox; there is nothing on disk to consult.
        if (live != null && live.invites().contains(viewer)) {
            return true;
        }
        if ((live != null ? live.members() : HouseMembers.load(dir)).isMember(viewer)) {
            return true;
        }
        HouseSettings settings = live != null ? live.settings() : HouseSettings.load(dir, slot);
        return settings.publish().isPublic();
    }

    /** Oldest submission first. Disk walk: call off the tick. */
    public List<PendingReview> pendingReview() {
        List<PendingReview> pending = new ArrayList<>();
        if (!Files.isDirectory(root)) {
            return pending;
        }
        try (java.util.stream.Stream<Path> ownerDirs = Files.list(root)) {
            ownerDirs.forEach(ownerDir -> {
                if (!Files.isDirectory(ownerDir)) {
                    return;
                }
                UUID owner = parseUuid(ownerDir.getFileName().toString());
                if (owner == null) {
                    return;
                }
                for (int slot = 1; slot <= MAX_SLOTS; slot++) {
                    Path dir = ownerDir.resolve(Integer.toString(slot));
                    if (!Files.isDirectory(dir)) {
                        continue;
                    }
                    House live = loaded.get(key(owner, slot));
                    HouseSettings settings = live != null ? live.settings() : HouseSettings.load(dir, slot);
                    if (settings.publish() == PublishState.PENDING) {
                        pending.add(new PendingReview(owner, slot, settings.name(), settings.icon(),
                                settings.submittedAt()));
                    }
                }
            });
        } catch (IOException e) {
            LOGGER.warn("Failed to scan houses for the review queue: {}", e.getMessage());
        }
        pending.sort(java.util.Comparator.comparingLong(PendingReview::submittedAt));
        return pending;
    }

    /**
     * Writes through live settings when loaded so an owner inside sees it without a reload, else straight to disk.
     */
    public boolean review(UUID owner, int slot, PublishState verdict, String note) {
        if (owner == null) {
            return false;
        }
        Path dir = root.resolve(owner.toString()).resolve(Integer.toString(slot));
        if (!Files.isDirectory(dir)) {
            return false;
        }
        House live = loaded.get(key(owner, slot));
        HouseSettings settings = live != null ? live.settings() : HouseSettings.load(dir, slot);
        settings.setPublish(verdict);
        settings.setReviewNote(note == null ? "" : note);
        // Stamp the approval: New This Week counts from the day it appears, not the day it was sent in.
        if (verdict == PublishState.PUBLISHED) {
            settings.setPublishedAt(System.currentTimeMillis());
        }
        settings.save();
        invalidateBrowseCache();
        return true;
    }

    /** Makes an invite last exactly one visit. The owner and members are unaffected. */
    public void revokeInviteOnLeave(net.minestom.server.instance.Instance instance, UUID player) {
        House house = byInstance(instance);
        if (house != null && !house.owner().equals(player)) {
            house.invites().remove(player);
        }
    }

    /** Live if loaded, else read from disk (off the tick on the miss path). */
    public HouseSettings settingsOf(UUID owner, int slot) {
        if (owner == null) {
            return null;
        }
        House live = loaded.get(key(owner, slot));
        if (live != null) {
            return live.settings();
        }
        Path dir = root.resolve(owner.toString()).resolve(Integer.toString(slot));
        return Files.isDirectory(dir) ? HouseSettings.load(dir, slot) : null;
    }

    /** Separate from the paid featured window: one is an opinion, the other a purchase. */
    public Boolean toggleStaffPick(UUID owner, int slot) {
        if (owner == null) {
            return null;
        }
        Path dir = root.resolve(owner.toString()).resolve(Integer.toString(slot));
        if (!Files.isDirectory(dir)) {
            return null;
        }
        House live = loaded.get(key(owner, slot));
        HouseSettings settings = live != null ? live.settings() : HouseSettings.load(dir, slot);
        boolean now = !settings.staffPick();
        settings.setStaffPick(now);
        settings.save();
        invalidateBrowseCache();
        return now;
    }

    public java.util.Collection<House> loadedHouses() {
        return loaded.values();
    }

    /** Disk-bound walk over every owner: call off the tick. */
    public List<PublicListing> browsePublic(int limit) {
        List<PublicListing> full = cachedPublic();
        return limit > 0 && full.size() > limit ? new ArrayList<>(full.subList(0, limit)) : full;
    }

    /** Uncapped; one scan feeds every browser category. Off the tick. */
    public List<PublicListing> browseAll() {
        return cachedPublic();
    }

    public void invalidateBrowseCache() {
        browseCache = null;
    }

    private List<PublicListing> cachedPublic() {
        List<PublicListing> cached = browseCache;
        if (cached != null && System.currentTimeMillis() - browseCacheAt < CACHE_TTL_MS) {
            return cached;
        }
        synchronized (this) {
            // Re-check under the lock so a burst of clicks scans once, not once per waiter.
            cached = browseCache;
            if (cached != null && System.currentTimeMillis() - browseCacheAt < CACHE_TTL_MS) {
                return cached;
            }
            List<PublicListing> scanned = scanPublic();
            browseCache = scanned;
            browseCacheAt = System.currentTimeMillis();
            return scanned;
        }
    }

    private List<PublicListing> scanPublic() {
        long now = System.currentTimeMillis();
        List<PublicListing> listings = new ArrayList<>();
        if (!Files.isDirectory(root)) {
            return listings;
        }
        try (java.util.stream.Stream<Path> ownerDirs = Files.list(root)) {
            ownerDirs.forEach(ownerDir -> {
                if (!Files.isDirectory(ownerDir)) {
                    return;
                }
                UUID owner = parseUuid(ownerDir.getFileName().toString());
                if (owner == null) {
                    return;
                }
                for (int slot = 1; slot <= MAX_SLOTS; slot++) {
                    Path dir = ownerDir.resolve(Integer.toString(slot));
                    if (!Files.isDirectory(dir)) {
                        continue;
                    }
                    House live = loaded.get(key(owner, slot));
                    HouseSettings settings = live != null ? live.settings() : HouseSettings.load(dir, slot);
                    if (!settings.publish().isPublic()) {
                        continue;
                    }
                    int visits = live != null
                            ? live.guestbook().size()
                            : com.mythicmc.sandboxmc.guestbook.Guestbook.load(dir).size();
                    listings.add(new PublicListing(owner, slot, settings.name(), settings.icon(),
                            visits, settings.starBank(), settings.isFeatured(now), settings.category(),
                            settings.staffPick(), settings.publishedAt()));
                }
            });
        } catch (IOException e) {
            LOGGER.warn("Failed to scan houses for the public browser: {}", e.getMessage());
        }
        listings.sort(java.util.Comparator
                .comparing(PublicListing::featured).reversed()
                .thenComparing(java.util.Comparator.comparingInt(PublicListing::stars).reversed())
                .thenComparing(java.util.Comparator.comparingInt(PublicListing::visits).reversed())
                .thenComparing(l -> l.name() == null ? "" : l.name().toLowerCase(java.util.Locale.ROOT)));
        return listings;
    }

    private static UUID parseUuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException | NullPointerException e) {
            return null;
        }
    }

    public void saveAll() {
        LOGGER.info("Saving {} loaded house(s)...", loaded.size());
        for (House house : loaded.values()) {
            saveQuietly(house, House::save);
        }
    }

    public void autosaveAll() {
        for (House house : loaded.values()) {
            saveQuietly(house, House::autosave);
        }
    }

    public void autosave(House house) {
        saveQuietly(house, House::autosave);
    }

    /** One house's save must never abort the sweep over the rest: log it and carry on. */
    private static void saveQuietly(House house, java.util.function.Consumer<House> how) {
        Saves.step("house " + house.owner() + "/" + house.slot(), () -> how.accept(house));
    }

    private static String key(UUID owner, int slot) {
        return owner + ":" + slot;
    }
}
