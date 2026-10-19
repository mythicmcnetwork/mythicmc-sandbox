package com.mythicmc.sandboxmc.worldgen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.npc.dialogue.Dialogue;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.util.AtomicWrite;
import com.mythicmc.sandboxmc.util.Saves;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorDef;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import com.mythicmc.sandboxmc.worldgen.gen.WorldInstance;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.timer.TaskSchedule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * Every world's manifest stays in memory; its instance is built on first entry and unloaded after IDLE_UNLOAD of
 * standing empty. Every player owns up to PER_PLAYER worlds; staff in admin mode make ownerless network worlds.
 */
public final class WorldStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(WorldStore.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String EXT = ".jworld";

    public static final int PER_PLAYER = 3;
    private static final long IDLE_UNLOAD_MILLIS = java.time.Duration.ofMinutes(5).toMillis();

    /**
     * Deleted worlds are moved to <worldsDir>/deleted/<id>-<millis>/ and purged after the same keep window as a
     * deleted sandbox.
     */
    private static final String ARCHIVE_DIR = "deleted";
    private static final java.time.Duration KEEP_DELETED =
            java.time.Duration.ofDays(com.mythicmc.sandboxmc.core.config.Env.getInt("SANDBOX_DELETED_KEEP_DAYS", 30));
    private static final java.time.Duration PURGE_SWEEP = java.time.Duration.ofHours(12);

    /** Ticks (10s at 20 tps) to wait for a retiring instance to drain before disposing it anyway. */
    private static final int DISPOSE_TIMEOUT_TICKS = 200;

    private final Path worldsDir;
    private final DecorationStore decorations;
    private final GeneratorStore generators;
    private final Map<String, WorldInstance> manifests = new ConcurrentHashMap<>();
    private final Map<String, SandboxWorld> loaded = new ConcurrentHashMap<>();
    private final Map<String, Long> lastUsed = new ConcurrentHashMap<>();
    public WorldStore(Path worldsDir, DecorationStore decorations, GeneratorStore generators) {
        this.worldsDir = worldsDir;
        this.decorations = decorations;
        this.generators = generators;
        try {
            Files.createDirectories(worldsDir);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create worlds dir " + worldsDir, e);
        }
    }

    public GeneratorStore generators() {
        return generators;
    }

    public void loadAll() {
        if (!Files.isDirectory(worldsDir)) {
            return;
        }
        try (Stream<Path> files = Files.list(worldsDir)) {
            files.filter(p -> p.getFileName().toString().endsWith(EXT)).forEach(this::loadOne);
        } catch (IOException e) {
            LOGGER.error("Failed to list worlds dir {}: {}", worldsDir, e.getMessage());
        }
        LOGGER.info("Loaded {} world manifest(s)", manifests.size());
    }

    private void loadOne(Path file) {
        try {
            WorldInstance world = GSON.fromJson(Files.readString(file), WorldInstance.class);
            if (world == null || world.id == null) {
                return;
            }
            manifests.put(world.id, world);
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to load world {}: {}", file, e.getMessage());
        }
    }

    /** The live world, built now if it is not loaded. Null only for an unknown id. */
    public SandboxWorld open(String id) {
        WorldInstance manifest = manifests.get(id);
        if (manifest == null) {
            return null;
        }
        lastUsed.put(id, System.currentTimeMillis());
        return loaded.computeIfAbsent(id, k -> build(manifest, null));
    }

    /** Checks once a minute; a world counts as used while anyone is inside or on their way in. */
    public void startIdleUnload() {
        MinecraftServer.getSchedulerManager().buildTask(() -> unloadIdle(System.currentTimeMillis()))
                .delay(java.time.Duration.ofMinutes(1))
                .repeat(java.time.Duration.ofMinutes(1))
                .schedule();
    }

    private void unloadIdle(long now) {
        for (SandboxWorld world : List.copyOf(loaded.values())) {
            if (!world.instance().getPlayers().isEmpty() || WorldEntry.isPending(world.instance())) {
                lastUsed.put(world.id(), now);
                continue;
            }
            if (now - lastUsed.getOrDefault(world.id(), now) < IDLE_UNLOAD_MILLIS) {
                continue;
            }
            try {
                world.save();
            } catch (RuntimeException e) {
                LOGGER.error("Keeping world {} loaded: saving its edits failed", world.id(), e);
                continue;
            }
            loaded.remove(world.id(), world);
            lastUsed.remove(world.id());
            world.dispose();
            LOGGER.info("Unloaded idle world {}", world.id());
        }
    }

    private SandboxWorld build(WorldInstance world, WorldDiffStore reuseDiffs) {
        GeneratorDef gen = generators.get(world.generatorId);
        return SandboxWorld.create(world, gen, buildSet(world), worldsDir, reuseDiffs);
    }

    /**
     * Rebuild in place and move every player in it into the fresh instance, then retire the old one. The replacement
     * reuses the live WorldDiffStore so unflushed edits carry over. Players are reconfigured (WorldEntry#routeTo),
     * not setInstance'd: a generator edit can change the dimension and a straight dimension change kicks the client.
     * toSpawn drops players at the new spawn instead of their current spot (for a reseed).
     */
    private SandboxWorld swap(SandboxWorld existing, boolean toSpawn) {
        SandboxWorld live = build(existing.world(), existing.diffs());
        loaded.put(existing.id(), live);
        Pos spawn = live.spawnPoint();
        for (Player player : List.copyOf(existing.instance().getPlayers())) {
            WorldEntry.routeTo(player, live.instance(), toSpawn ? spawn : player.getPosition());
        }
        disposeWhenEmpty(existing);
        return live;
    }

    /**
     * A reconfigure empties the old instance a tick or two later with no future to await, so poll, bounded by
     * DISPOSE_TIMEOUT_TICKS (past it dispose skips the unregister and detaches the listeners).
     */
    private void disposeWhenEmpty(SandboxWorld world) {
        int[] ticksLeft = {DISPOSE_TIMEOUT_TICKS};
        MinecraftServer.getSchedulerManager().submitTask(() -> {
            if (world.instance().getPlayers().isEmpty() || --ticksLeft[0] <= 0) {
                world.dispose();
                return TaskSchedule.stop();
            }
            return TaskSchedule.tick(1);
        });
    }

    /** Null when {@code owner} already has PER_PLAYER worlds. A null owner makes a network world. */
    public synchronized WorldInstance create(String name, String generatorId, long seed, UUID owner) {
        if (owner != null && ownedBy(owner) >= PER_PLAYER) {
            return null;
        }
        WorldInstance world = new WorldInstance();
        world.id = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        world.name = name;
        world.ownerUuid = owner == null ? null : owner.toString();
        world.generatorId = generatorId == null ? "default" : generatorId;
        world.seed = seed;
        world.createdMillis = System.currentTimeMillis();
        save(world);
        manifests.put(world.id, world);
        return world;
    }

    /**
     * Biome colours are only read from the registry a client gets at login, so players are sent back through the
     * configuration phase, which resends it and respawns them into the new instance.
     */
    public boolean applyLive(String id) {
        SandboxWorld existing = loaded.get(id);
        if (existing == null) {
            // Not loaded: the next build reads the current generator anyway.
            return manifests.containsKey(id);
        }
        save(existing.world());
        swap(existing, false);
        return true;
    }

    public int applyLiveForGenerator(String generatorId) {
        int count = 0;
        for (WorldInstance world : worldsOfGenerator(generatorId)) {
            if (applyLive(world.id)) {
                count++;
            }
        }
        return count;
    }

    /** Anyone inside is sent home first; the files are archived, not removed. */
    public boolean delete(String id) {
        if (!manifests.containsKey(id)) {
            return false;
        }
        SandboxWorld world = loaded.get(id);
        if (world != null) {
            // Saved first so the archive keeps the latest edits; a failed save throws before anything is removed.
            world.save();
        }
        manifests.remove(id);
        loaded.remove(id);
        lastUsed.remove(id);
        if (world != null) {
            for (Player player : List.copyOf(world.instance().getPlayers())) {
                WorldEntry.sendHome(player);
            }
            disposeWhenEmpty(world);
        }
        try {
            archive(id, System.currentTimeMillis());
        } catch (IOException e) {
            LOGGER.warn("Failed to archive world files for {}: {}", id, e.getMessage());
        }
        return true;
    }

    void archive(String id, long nowMillis) throws IOException {
        Path target = worldsDir.resolve(ARCHIVE_DIR).resolve(id + "-" + nowMillis);
        Files.createDirectories(target);
        for (String name : List.of(id + EXT, id + ".diffs.json")) {
            Path source = worldsDir.resolve(name);
            if (Files.exists(source)) {
                Files.move(source, target.resolve(name), java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            }
        }
        LOGGER.info("Archived deleted world {} to {}", id, target);
    }

    public void startDeletedPurge() {
        MinecraftServer.getSchedulerManager()
                .buildTask(() -> java.util.concurrent.CompletableFuture.runAsync(
                        () -> purgeDeleted(System.currentTimeMillis())))
                .delay(java.time.Duration.ofMinutes(5))
                .repeat(PURGE_SWEEP)
                .schedule();
    }

    void purgeDeleted(long nowMillis) {
        Path archive = worldsDir.resolve(ARCHIVE_DIR);
        if (!Files.isDirectory(archive)) {
            return;
        }
        long cutoff = nowMillis - KEEP_DELETED.toMillis();
        try (Stream<Path> entries = Files.list(archive)) {
            for (Path entry : (Iterable<Path>) entries::iterator) {
                if (deletedAt(entry, nowMillis) >= cutoff) continue;
                try (Stream<Path> tree = Files.walk(entry)) {
                    for (Path path : tree.sorted(java.util.Comparator.reverseOrder()).toList()) {
                        Files.deleteIfExists(path);
                    }
                }
                LOGGER.info("Purged archived world {}", entry);
            }
        } catch (IOException e) {
            LOGGER.warn("Failed to purge archived worlds in {}: {}", archive, e.getMessage());
        }
    }

    private static long deletedAt(Path archived, long nowMillis) {
        String name = archived.getFileName().toString();
        int dash = name.lastIndexOf('-');
        if (dash >= 0) {
            try {
                return Long.parseLong(name.substring(dash + 1));
            } catch (NumberFormatException e) {
                LOGGER.warn("Keeping archived world {}: no delete time in its name", archived);
            }
        }
        return nowMillis;
    }

    public boolean reseed(String id, long newSeed) {
        WorldInstance world = manifests.get(id);
        if (world == null) {
            return false;
        }
        world.seed = newSeed;
        save(world);
        SandboxWorld existing = loaded.get(id);
        if (existing != null) {
            swap(existing, true);
        }
        return true;
    }

    public boolean addDecoration(String id, WorldInstance.DecorationRef ref) {
        WorldInstance world = manifests.get(id);
        if (world == null) {
            return false;
        }
        world.decorations.add(ref);
        save(world);
        SandboxWorld existing = loaded.get(id);
        if (existing != null) {
            swap(existing, false);
        }
        return true;
    }

    private DecorationSet buildSet(WorldInstance world) {
        List<Decoration> loaded = new ArrayList<>();
        for (WorldInstance.DecorationRef ref : world.decorations) {
            try {
                Decoration decoration = decorations.load(UUID.fromString(ref.ownerUuid), ref.decorationId);
                if (decoration != null) {
                    loaded.add(decoration);
                }
            } catch (IllegalArgumentException e) {
                LOGGER.warn("Bad decoration ref in world {}: {}", world.id, e.getMessage());
            }
        }
        return new DecorationSet(loaded);
    }

    private void save(WorldInstance world) {
        try {
            AtomicWrite.writeString(worldsDir.resolve(world.id + EXT), GSON.toJson(world));
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to save world {}: {}", world.id, e.getMessage());
        }
    }

    public SandboxWorld byInstance(Instance instance) {
        if (instance == null) {
            return null;
        }
        for (SandboxWorld world : loaded.values()) {
            if (world.instance() == instance) {
                return world;
            }
        }
        return null;
    }

    public Map<String, Dialogue> dialoguesFor(Instance instance) {
        SandboxWorld world = byInstance(instance);
        return world == null ? null : world.dialogues();
    }

    public Map<String, List<ActionInstance>> functionsFor(Instance instance) {
        SandboxWorld world = byInstance(instance);
        return world == null ? null : world.functions();
    }

    /**
     * Distinct from any house key (a UUID owner is never the literal "world"), so each world keeps its own stats.
     */
    public String scopeFor(Instance instance) {
        SandboxWorld world = byInstance(instance);
        return world == null ? null : "world-" + world.id();
    }

    public List<WorldInstance> worldsOfGenerator(String generatorId) {
        List<WorldInstance> out = new ArrayList<>();
        for (WorldInstance world : manifests.values()) {
            if (world.generatorId != null && world.generatorId.equals(generatorId)) {
                out.add(world);
            }
        }
        return out;
    }

    public WorldInstance get(String id) {
        return manifests.get(id);
    }

    /** Loaded worlds only: edit counts and live state exist only while a world is loaded. */
    public SandboxWorld loaded(String id) {
        return loaded.get(id);
    }

    public int ownedBy(UUID owner) {
        String key = owner.toString();
        int count = 0;
        for (WorldInstance world : manifests.values()) {
            if (key.equals(world.ownerUuid)) {
                count++;
            }
        }
        return count;
    }

    /** Every player may create worlds, up to {@link #PER_PLAYER}. */
    public boolean mayUse(Player player) {
        return player != null;
    }

    /** Admin mode sees every world; others their own plus the network worlds. */
    public boolean mayEnter(Player player, WorldInstance world) {
        if (AdminMode.isActive(player)) {
            return true;
        }
        return mayUse(player) && (world.ownerUuid == null || isOwner(player, world));
    }

    public boolean mayManage(Player player, WorldInstance world) {
        return AdminMode.isActive(player) || (mayUse(player) && isOwner(player, world));
    }

    public static boolean isOwner(Player player, WorldInstance world) {
        return world.ownerUuid != null && world.ownerUuid.equals(player.getUuid().toString());
    }

    /** Own worlds first, then network worlds, then (admin mode only) everyone else's; each by creation. */
    public List<WorldInstance> visibleTo(Player player) {
        List<WorldInstance> out = new ArrayList<>();
        for (WorldInstance world : manifests.values()) {
            if (mayEnter(player, world)) {
                out.add(world);
            }
        }
        out.sort(java.util.Comparator.<WorldInstance>comparingInt(w -> isOwner(player, w) ? 0 : w.ownerUuid == null ? 1 : 2)
                .thenComparingLong(w -> w.createdMillis));
        return out;
    }

    /** Each world's two writes are isolated, so one unwritable world costs only itself. */
    public void saveAll() {
        for (SandboxWorld world : loaded.values()) {
            Saves.step("diffs for world " + world.id(), world::save);
            Saves.step("manifest for world " + world.id(), () -> save(world.world()));
        }
    }
}
