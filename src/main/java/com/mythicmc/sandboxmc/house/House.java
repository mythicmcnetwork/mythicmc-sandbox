package com.mythicmc.sandboxmc.house;

import com.mythicmc.sandboxmc.bounds.BoundedInstanceContainer;
import com.mythicmc.sandboxmc.bounds.WorldBounds;
import com.mythicmc.sandboxmc.bounds.WorldBoundsService;
import com.mythicmc.sandboxmc.container.ContainerStore;
import com.mythicmc.sandboxmc.guestbook.Guestbook;
import com.mythicmc.sandboxmc.item.CustomItemStore;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.particle.AmbientParticleStore;
import com.mythicmc.sandboxmc.region.HouseRegions;
import com.mythicmc.sandboxmc.scoreboard.ScoreboardConfig;
import com.mythicmc.sandboxmc.stars.StarLadder;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.util.Saves;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.WorldBorder;
import net.minestom.server.instance.block.Block;
import net.minestom.server.world.DimensionType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

public final class House {

    private static final Logger LOGGER = LoggerFactory.getLogger(House.class);

    private final com.mythicmc.sandboxmc.engine.HouseClock engineClock = new com.mythicmc.sandboxmc.engine.HouseClock();

    // PLATFORM is the tier-0 edge, kept in step with StarLadder.TIER_SIZES[0]. The plot is anchored at the origin and
    // only grows, so SPAWN stays on grass at every tier.
    private static final int PLATFORM = 500;
    private static final int GROUND_Y = 0;
    private static final int MIN_Y = -64;
    private static final int MAX_Y = 319;
    public static final Pos SPAWN = new Pos(PLATFORM / 2.0, GROUND_Y + 1, PLATFORM / 2.0);

    // Shared by every load of this slot until deletion, including handles retained by old editors.
    private java.util.concurrent.atomic.AtomicBoolean dataLifetime = new java.util.concurrent.atomic.AtomicBoolean(true);

    void dataLifetime(java.util.concurrent.atomic.AtomicBoolean lifetime) { this.dataLifetime = lifetime; }

    public boolean dataActive() { return dataLifetime.get(); }

    private final UUID owner;
    private final int slot;
    private final InstanceContainer instance;
    private final HouseEntityStore entityStore;
    private final ScoreboardConfig scoreboard;
    private final HouseSettings settings;
    private final GameRules gameRules;
    private final CustomItemStore customItems;
    private final Guestbook guestbook;
    private final AmbientParticleStore ambientParticles;
    private final HouseRegions regions;
    private final StoredNpcStore storedNpcs;
    private final HouseMembers members;
    private final HouseInvites invites;
    private final ContainerStore containers;
    private final LastPositions lastPositions;
    // Holder so the generator lambda, built in create() before this House exists, reads the live value applyPlotSize
    // writes.
    private final AtomicInteger plotSize;
    // Last autosave's in-flight Polar write; tick thread only.
    private java.util.concurrent.CompletableFuture<Void> chunkSave =
            java.util.concurrent.CompletableFuture.completedFuture(null);

    private House(UUID owner, int slot, InstanceContainer instance, HouseEntityStore entityStore,
                  ScoreboardConfig scoreboard, HouseSettings settings, GameRules gameRules,
                  CustomItemStore customItems, Guestbook guestbook, AmbientParticleStore ambientParticles,
                  HouseRegions regions, StoredNpcStore storedNpcs, HouseMembers members,
                  HouseInvites invites, ContainerStore containers, LastPositions lastPositions,
                  AtomicInteger plotSize) {
        this.owner = owner;
        this.slot = slot;
        this.instance = instance;
        this.entityStore = entityStore;
        this.scoreboard = scoreboard;
        this.settings = settings;
        this.gameRules = gameRules;
        this.customItems = customItems;
        this.guestbook = guestbook;
        this.ambientParticles = ambientParticles;
        this.regions = regions;
        this.storedNpcs = storedNpcs;
        this.members = members;
        this.invites = invites;
        this.containers = containers;
        this.lastPositions = lastPositions;
        this.plotSize = plotSize;
    }

    static House create(UUID owner, int slot, java.nio.file.Path dir) {
        try (var admission = com.mythicmc.sandboxmc.house.storage.HouseChunkStreaming.acquireCold(() -> true)) {
            return create(owner, slot, dir, admission);
        }
    }

    static House create(UUID owner, int slot, java.nio.file.Path dir,
                        com.mythicmc.sandboxmc.house.storage.HouseChunkStreaming.ColdAdmission admission) {
        com.mythicmc.sandboxmc.house.storage.HouseChunkStreaming.requireAsyncColdCaller();
        admission.requireHeld();
        HouseSettings settings = HouseSettings.load(dir, slot);
        AtomicInteger plotSize = new AtomicInteger(StarLadder.sizeForTier(settings.plotTier()));

        net.minestom.server.instance.ChunkLoader loader = HouseWorld.loader(dir, plotSize.get());
        // BoundedInstanceContainer clamps programmatic writes (fluid spread); the WorldBounds listeners only catch
        // player actions. CreativeInstance (a subclass) lets the ported build tools resolve their job queue,
        // broadcaster and bounds from the instance.
        com.mythicmc.sandboxmc.build.CreativeInstance instance =
                new com.mythicmc.sandboxmc.build.CreativeInstance(DimensionType.OVERWORLD, loader, dir);
        instance.setOwner(owner);
        instance.beginInitialPreparation();
        MinecraftServer.getInstanceManager().registerInstance(instance);
        try {
            instance.setChunkSupplier(com.mythicmc.sandboxmc.bounds.FencedLightingChunk::new);
            instance.eventNode().addListener(net.minestom.server.event.instance.AddEntityToInstanceEvent.class, event -> {
                if (instance.isInitiallyPreparing() || !instance.isWritable()) event.setCancelled(true);
            });
            applyBorderAndBounds(instance, plotSize.get());
            // Only runs for chunks Anvil has no saved copy of, so it never overwrites edits; it reads the live plot
            // size so a grown plot fills to the current edge.
            instance.setGenerator(unit -> {
                int size = plotSize.get();
                Point start = unit.absoluteStart();
                Point end = start.add(unit.size());
                int minX = Math.max(0, start.blockX());
                int minZ = Math.max(0, start.blockZ());
                int maxX = Math.min(size, end.blockX());
                int maxZ = Math.min(size, end.blockZ());
                if (minX >= maxX || minZ >= maxZ) {
                    return;
                }
                unit.modifier().fill(new Vec(minX, GROUND_Y, minZ), new Vec(maxX, GROUND_Y + 1, maxZ), Block.GRASS_BLOCK);
            });

            House house = new House(owner, slot, instance, new HouseEntityStore(dir),
                    ScoreboardConfig.load(dir), settings, GameRules.load(dir),
                    new CustomItemStore(dir.resolve("custom-items")), Guestbook.load(dir),
                    new AmbientParticleStore(dir), new HouseRegions(dir), new StoredNpcStore(dir),
                    HouseMembers.load(dir), HouseInvites.empty(), new ContainerStore(dir), LastPositions.load(dir),
                    plotSize);
            com.mythicmc.sandboxmc.house.storage.HouseChunkStreaming.prepareCold(
                    instance, house.worldSpawn(), instance.viewDistance() + 1,
                    new com.mythicmc.sandboxmc.house.storage.InitialLightTemplates.FlatTerrain(plotSize.get(), GROUND_Y), admission);
            instance.completeInitialPreparation();
            house.spawnStoredEntities();
            return house;
        } catch (RuntimeException failure) {
            try {
                MinecraftServer.getInstanceManager().unregisterInstance(instance);
            } catch (RuntimeException cleanupFailure) {
                failure.addSuppressed(cleanupFailure);
            } finally {
                WorldBoundsService.clear(instance);
            }
            throw failure;
        }
    }

    /** The border is the visual; WorldBoundsService is the authoritative bound. Vertically the full MIN_Y..MAX_Y. */
    private static void applyBorderAndBounds(InstanceContainer instance, int size) {
        instance.setWorldBorder(WorldBorder.DEFAULT_BORDER
                .withDiameter(size)
                .withCenter(size / 2.0, size / 2.0));
        WorldBoundsService.set(instance, WorldBounds.box(0, size, MIN_Y, MAX_Y));
    }

    private void spawnStoredEntities() {
        List<EntitySnapshot> snapshots = entityStore.load();
        for (EntitySnapshot snapshot : snapshots) {
            Entity entity = snapshot.toEntity();
            if (entity == null) {
                continue;
            }
            if (entity instanceof com.mythicmc.sandboxmc.hologram.HologramEntity holo) {
                entity.setInstance(instance, snapshot.position()).thenRun(holo::placeHologram);
            } else if (entity instanceof Npc npc) {
                entity.setInstance(instance, snapshot.position());
                migrateNpcHologram(npc, snapshot);
            } else {
                entity.setInstance(instance, snapshot.position());
            }
        }
        if (!snapshots.isEmpty()) {
            LOGGER.info("Loaded {} entities into house {}/{}", snapshots.size(), owner, slot);
        }
    }

    /**
     * Migrates a legacy NPC-owned hologram (npc.hologramLines) into its own linked HologramEntity at the NPC's head,
     * once; the next save drops the lines.
     */
    private void migrateNpcHologram(Npc npc, EntitySnapshot snapshot) {
        EntitySnapshot.NpcData data = snapshot.npc();
        if (data == null || data.hologramLines() == null || data.hologramLines().isEmpty()) {
            return;
        }
        var holo = new com.mythicmc.sandboxmc.hologram.HologramEntity();
        holo.hologram().setLines(data.hologramLines());
        holo.linkFromSave(npc.engineId());
        holo.setInstance(instance, npc.headAnchor()).thenRun(holo::placeHologram);
        LOGGER.info("Migrated an NPC hologram to a linked hologram in house {}/{}", owner, slot);
    }

    /** Shutdown save: blocks until the chunks are on disk. */
    public synchronized void save() {
        chunkSave.handle((ignored, failure) -> null).join();
        flush().join();
        LOGGER.info("Saved house {}/{}", owner, slot);
    }

    /** Periodic save: does not block the tick thread; an in-flight block write is reused. */
    public synchronized java.util.concurrent.CompletableFuture<Void> autosave() {
        if (!chunkSave.isDone()) {
            LOGGER.debug("Skipping chunk autosave for house {}/{}: previous write still running", owner, slot);
            // A last-player departure still captures the latest sidecars while blocks are pending.
            chunkSave = java.util.concurrent.CompletableFuture.allOf(chunkSave,
                    saveSidecarsAsync());
            return chunkSave;
        }
        var sidecars = saveSidecarsAsync();
        chunkSave = java.util.concurrent.CompletableFuture.allOf(sidecars, saveChunks(1));
        return chunkSave;
    }

    private java.util.concurrent.CompletableFuture<Void> saveSidecarsAsync() {
        var sidecars = com.mythicmc.sandboxmc.util.AtomicWrite.async(this::saveSidecars);
        sidecars.whenComplete((ignored, error) -> {
            if (error != null) {
                LOGGER.error("House {}/{} sidecar autosave failed", owner, slot, error);
                MinecraftServer.getSchedulerManager().scheduleNextTick(() -> warnSaveFailed(List.of("sidecars")));
            }
        });
        return sidecars;
    }

    private java.util.concurrent.CompletableFuture<Void> flush() {
        java.util.concurrent.CompletableFuture<Void> sidecars;
        try {
            saveSidecars();
            sidecars = java.util.concurrent.CompletableFuture.completedFuture(null);
        } catch (RuntimeException failure) {
            sidecars = java.util.concurrent.CompletableFuture.failedFuture(failure);
        }
        // Still attempt block persistence if a sidecar failed, while keeping the final barrier failed.
        return java.util.concurrent.CompletableFuture.allOf(sidecars, saveChunks(1));
    }

    /**
     * Failure stays exceptional after retries so eviction, backup and shutdown never treat a failed save as
     * permission to discard in-memory edits.
     */
    private java.util.concurrent.CompletableFuture<Void> saveChunks(int attempt) {
        return instance.saveChunksToStorage().exceptionallyCompose(error -> {
            LOGGER.error("Chunk save failed for house {}/{}, attempt {} of {}",
                    owner, slot, attempt, Saves.ATTEMPTS, error);
            if (attempt < Saves.ATTEMPTS) {
                return saveChunks(attempt + 1);
            }
            warnSaveFailed(List.of("blocks"));
            return java.util.concurrent.CompletableFuture.failedFuture(error);
        });
    }

    /**
     * Each sidecar is independent: nothing is skipped after a failure and the combined barrier fails once all have
     * had their chance. Anything still unwritten after Saves#ATTEMPTS is logged and the players on the plot are told.
     */
    private void saveSidecars() {
        List<String> lost = new ArrayList<>();
        sidecar(lost, "entities", () -> entityStore.save(instance.getEntities()));
        sidecar(lost, "scoreboard", scoreboard::save);
        sidecar(lost, "settings", settings::save);
        sidecar(lost, "game rules", gameRules::save);
        sidecar(lost, "guestbook", guestbook::save);
        sidecar(lost, "ambient particles", ambientParticles::save);
        sidecar(lost, "regions", regions::save);
        sidecar(lost, "members", members::save);
        // invites are session-scoped and never hit disk, see HouseInvites
        sidecar(lost, "containers", containers::save);
        sidecar(lost, "last positions", lastPositions::save);
        if (instance instanceof com.mythicmc.sandboxmc.build.CreativeInstance creative) {
            sidecar(lost, "world storage", () -> creative.getWorldStorage().save());
        }
        if (!lost.isEmpty()) {
            warnSaveFailed(lost);
            throw new IllegalStateException("House sidecars were not persisted: " + String.join(", ", lost));
        }
    }

    /**
     * Each save() reports whether it landed instead of only logging its own IOException, so a full disk reaches
     * warnSaveFailed.
     */
    private void sidecar(List<String> lost, String what, java.util.function.BooleanSupplier save) {
        if (!Saves.retry(what + " for house " + owner + "/" + slot, save)) {
            lost.add(what);
        }
    }

    /**
     * Deliberately vague about the cause: the player can only stop building and fetch someone who can read the log.
     */
    private void warnSaveFailed(List<String> lost) {
        LOGGER.error("Save failed for house {}/{} after {} attempts, not written: {}",
                owner, slot, Saves.ATTEMPTS, String.join(", ", lost));
        for (Player player : instance.getPlayers()) {
            // A banner (Msg.pit), not Msg.error: the one failure a player must not scroll past. Do not demote it.
            Msg.banner(player, Msg.ERROR, Strings.text("house.house.save-failed.banner"),
                    Strings.text("house.house.save-failed.reason"));
            Msg.line(player, Strings.text("house.house.save-failed.contact-admin"));
        }
    }

    HouseEntityStore entityStore() {
        return entityStore;
    }

    public com.mythicmc.sandboxmc.engine.HouseClock engineClock() {
        return engineClock;
    }

    public InstanceContainer instance() {
        return instance;
    }

    public ScoreboardConfig scoreboard() {
        return scoreboard;
    }

    public HouseSettings settings() {
        return settings;
    }

    public GameRules gameRules() {
        return gameRules;
    }

    public CustomItemStore customItems() {
        return customItems;
    }

    public Guestbook guestbook() {
        return guestbook;
    }

    public AmbientParticleStore ambientParticles() {
        return ambientParticles;
    }

    public HouseRegions regions() {
        return regions;
    }

    public StoredNpcStore storedNpcs() {
        return storedNpcs;
    }

    public HouseMembers members() {
        return members;
    }

    public HouseInvites invites() {
        return invites;
    }

    public ContainerStore containers() {
        return containers;
    }

    public int plotSize() {
        return plotSize.get();
    }

    /** Callers update HouseSettings#setPlotTier and save separately. */
    public void applyPlotSize(int newSize) {
        int old = plotSize.get();
        if (newSize <= old) {
            return;
        }
        plotSize.set(newSize);
        applyBorderAndBounds(instance, newSize);
        fillNewGrass(old, newSize);
    }

    /**
     * Chunk loads happen off the tick: blocking on loadChunk().join() plus an O(size^2) fill would freeze the server
     * and drop players. The grass fill runs on the instance scheduler once the chunks are ready.
     * Already-saved boundary chunks do not regenerate, hence the direct fill.
     */
    private void fillNewGrass(int from, int to) {
        int maxChunk = (to - 1) >> 4;
        List<java.util.concurrent.CompletableFuture<?>> loads = new java.util.ArrayList<>();
        for (int cx = 0; cx <= maxChunk; cx++) {
            for (int cz = 0; cz <= maxChunk; cz++) {
                loads.add(instance.loadChunk(cx, cz));
            }
        }
        java.util.concurrent.CompletableFuture
                .allOf(loads.toArray(java.util.concurrent.CompletableFuture[]::new))
                .thenRun(() -> instance.scheduler().scheduleNextTick(() -> {
                    for (int x = 0; x < to; x++) {
                        for (int z = 0; z < to; z++) {
                            if (x >= from || z >= from) {
                                instance.setBlock(x, GROUND_Y, z, Block.GRASS_BLOCK);
                            }
                        }
                    }
                }));
    }

    /** Guests only; the owner still spawns at SPAWN. */
    public Pos visitorSpawn() {
        Pos worldSpawn = waypointSpawn();
        if (worldSpawn != null) {
            return worldSpawn;
        }
        Pos spawn = settings.visitorSpawn();
        return spawn != null ? spawn : SPAWN;
    }

    public Pos worldSpawn() {
        Pos spawn = waypointSpawn();
        return spawn != null ? spawn : SPAWN;
    }

    /**
     * Where {@code player} enters: where they last left, unless the owner turned on Always Spawn At Spawn, they have
     * never left, that spot is now outside the plot, or they are already here (then they asked for the spawn).
     */
    public Pos arrival(Player player, Pos spawn) {
        if (settings.alwaysSpawnAtSpawn() || player.getInstance() == instance) {
            return spawn;
        }
        Pos last = lastPositions.get(player.getUuid());
        return last != null && com.mythicmc.sandboxmc.bounds.WorldBoundsService.allows(instance, last) ? last : spawn;
    }

    /** Call while the player still stands in this house, before they move out of it. */
    public void recordLeaving(Player player) {
        if (player.getInstance() == instance && !com.mythicmc.sandboxmc.cinematic.CinematicPlayback.isPlaying(player)) {
            lastPositions.record(player.getUuid(), player.getPosition());
        }
    }

    private Pos waypointSpawn() {
        if (!(instance instanceof com.mythicmc.sandboxmc.build.CreativeInstance creative)) {
            return null;
        }
        com.mythicmc.sandboxmc.build.storage.datainworld.waypoints.WaypointStorage waypoint =
                creative.getWorldStorage().getWaypoints().getWorldSpawn();
        return waypoint == null ? null : waypoint.getPosition();
    }

    public UUID owner() {
        return owner;
    }

    public int slot() {
        return slot;
    }
}
