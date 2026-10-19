package com.mythicmc.sandboxmc.worldedit;

import com.mythicmc.sandboxmc.util.AtomicWrite;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Disk-backed store of every player's blueprint library: the metadata index, the per-player cap and the share-code registry.
 * Layout under {@code data/players/blueprints/}: {@code <owner-uuid>/index.json} (BlueprintMeta list, creation order),
 * {@code <owner-uuid>/<id>.sbp}, {@code codes.json} (code -> "owner-uuid:id"). Every mutation writes through immediately, so a
 * crash loses at most the in-flight edit. Sharing is server-local.
 */
public final class BlueprintStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(BlueprintStore.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type LIST_TYPE = new TypeToken<List<BlueprintMeta>>() {}.getType();
    private static final Type CODES_TYPE = new TypeToken<Map<String, String>>() {}.getType();

    private static final String INDEX = "index.json";
    private static final String CODES = "codes.json";
    private static final String EXT = ".sbp";
    private static final String DELETED_DIR = "_deleted";
    private static final java.time.Duration KEEP_DELETED =
            java.time.Duration.ofDays(com.mythicmc.sandboxmc.core.config.Env.getInt("SANDBOX_DELETED_KEEP_DAYS", 30));
    // Share codes read clearly out loud and never confuse 0/O or 1/I/L.
    private static final String CODE_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";

    /** Where menus run blueprint saves, loads and imports: each touches disk and must stay off the tick. */
    public static final java.util.concurrent.ExecutorService IO = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "blueprint-io");
        thread.setDaemon(true);
        return thread;
    });

    public static final int MAX_BLUEPRINTS = 10_000;
    /** Most blueprints made by someone else one account may hold: each import is a full file copy. */
    public static final int MAX_IMPORTS = 200;
    /** Import attempts per player per minute, bad codes included, so share codes cannot be enumerated. */
    public static final int IMPORTS_PER_MINUTE = 5;
    private static final long IMPORT_WINDOW_MILLIS = 60_000L;
    // Player -> {window start millis, attempts}; stale windows are pruned as it grows.
    private final Map<UUID, long[]> importWindows = new ConcurrentHashMap<>();

    private final Path root;
    private final Map<String, List<BlueprintMeta>> byPlayer = new ConcurrentHashMap<>();
    private final Map<String, String> codes = new ConcurrentHashMap<>();

    public BlueprintStore(Path root) {
        this.root = root;
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create blueprints dir " + root, e);
        }
        loadCodes();
    }

    public synchronized List<BlueprintMeta> list(UUID owner) {
        return new ArrayList<>(forPlayer(owner.toString()));
    }

    public synchronized int count(UUID owner) {
        return forPlayer(owner.toString()).size();
    }

    public synchronized boolean atMax(UUID owner) {
        return forPlayer(owner.toString()).size() >= MAX_BLUEPRINTS;
    }

    public synchronized boolean atImportMax(UUID owner) {
        String self = owner.toString();
        return list(owner).stream().filter(meta -> !self.equals(meta.authorUuid())).count() >= MAX_IMPORTS;
    }

    /**
     * Counts one import attempt; true when over {@link #IMPORTS_PER_MINUTE} and it must be refused. Call before every
     * {@link #importByCode}, whatever the code.
     */
    public synchronized boolean importRateLimited(UUID importer, long nowMillis) {
        if (importWindows.size() > 512) {
            importWindows.values().removeIf(w -> nowMillis - w[0] >= IMPORT_WINDOW_MILLIS);
        }
        long[] window = importWindows.computeIfAbsent(importer, k -> new long[]{nowMillis, 0});
        if (nowMillis - window[0] >= IMPORT_WINDOW_MILLIS) {
            window[0] = nowMillis;
            window[1] = 0;
        }
        return ++window[1] > IMPORTS_PER_MINUTE;
    }

    public synchronized BlueprintMeta get(UUID owner, String id) {
        for (BlueprintMeta meta : forPlayer(owner.toString())) {
            if (meta.id().equals(id)) {
                return meta;
            }
        }
        return null;
    }

    public synchronized Clipboard load(UUID owner, String id) {
        try {
            return BlueprintIO.read(fileFor(owner.toString(), id));
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to read blueprint {}/{}: {}", owner, id, e.getMessage());
            return null;
        }
    }

    /**
     * Saves {@code clip} as a new blueprint for {@code owner} (recorded as author), or null if at the cap or the write
     * failed.
     */
    public synchronized BlueprintMeta save(UUID owner, String ownerName, String name, Clipboard clip) {
        List<BlueprintMeta> list = forPlayer(owner.toString());
        if (list.size() >= MAX_BLUEPRINTS) {
            return null;
        }
        String id = freshId(list);
        BlueprintMeta meta = new BlueprintMeta(id, name, owner.toString(), ownerName,
                System.currentTimeMillis(), clip.dx, clip.dy, clip.dz, countNonAir(clip), null);
        try {
            BlueprintIO.write(fileFor(owner.toString(), id), clip, meta);
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to write blueprint {}/{}: {}", owner, id, e.getMessage());
            return null;
        }
        list.add(meta);
        saveIndex(owner.toString());
        return meta;
    }

    public synchronized boolean rename(UUID owner, String id, String newName) {
        List<BlueprintMeta> list = forPlayer(owner.toString());
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id().equals(id)) {
                list.set(i, list.get(i).withName(newName));
                saveIndex(owner.toString());
                return true;
            }
        }
        return false;
    }

    public synchronized boolean delete(UUID owner, String id) {
        List<BlueprintMeta> list = forPlayer(owner.toString());
        for (int i = 0; i < list.size(); i++) {
            BlueprintMeta meta = list.get(i);
            if (meta.id().equals(id)) {
                list.remove(i);
                try {
                    archive(owner, id, System.currentTimeMillis());
                } catch (IOException e) {
                    LOGGER.warn("Failed to delete blueprint file {}/{}: {}", owner, id, e.getMessage());
                }
                if (meta.shareCode() != null && codes.remove(meta.shareCode()) != null) {
                    saveCodes();
                }
                saveIndex(owner.toString());
                return true;
            }
        }
        return false;
    }

    /** Publishes a share code (idempotent), or null if the player has no such blueprint. */
    public synchronized String share(UUID owner, String id) {
        List<BlueprintMeta> list = forPlayer(owner.toString());
        for (int i = 0; i < list.size(); i++) {
            BlueprintMeta meta = list.get(i);
            if (meta.id().equals(id)) {
                if (meta.shareCode() != null) {
                    return meta.shareCode();
                }
                String code = freshCode();
                list.set(i, meta.withShareCode(code));
                codes.put(code, owner.toString() + ":" + id);
                saveIndex(owner.toString());
                saveCodes();
                return code;
            }
        }
        return null;
    }

    /**
     * Copies the blueprint behind {@code code} into {@code importer}'s library, keeping the original author. Null if
     * the code is unknown, the source is gone, or either cap is hit (check {@link #atMax} and {@link #atImportMax} to
     * tell which).
     */
    public synchronized BlueprintMeta importByCode(UUID importer, String code) {
        if (atImportMax(importer)) {
            return null;
        }
        String ref = codes.get(normalizeCode(code));
        if (ref == null) {
            return null;
        }
        int sep = ref.indexOf(':');
        if (sep < 0) {
            return null;
        }
        String srcOwner = ref.substring(0, sep);
        String srcId = ref.substring(sep + 1);
        BlueprintMeta src;
        try {
            src = get(UUID.fromString(srcOwner), srcId);
        } catch (IllegalArgumentException e) {
            src = null;
        }
        if (src == null) {
            // Dangling code (source deleted): drop it.
            if (codes.remove(normalizeCode(code)) != null) {
                saveCodes();
            }
            return null;
        }
        List<BlueprintMeta> mine = forPlayer(importer.toString());
        if (mine.size() >= MAX_BLUEPRINTS) {
            return null;
        }
        String newId = freshId(mine);
        try {
            Files.createDirectories(root.resolve(importer.toString()));
            Files.copy(fileFor(srcOwner, srcId), fileFor(importer.toString(), newId),
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LOGGER.error("Failed to copy blueprint {} for importer {}: {}", code, importer, e.getMessage());
            return null;
        }
        BlueprintMeta copy = new BlueprintMeta(newId, src.name(), src.authorUuid(), src.authorName(),
                System.currentTimeMillis(), src.dx(), src.dy(), src.dz(), src.blockCount(), null);
        mine.add(copy);
        saveIndex(importer.toString());
        return copy;
    }

    public synchronized void saveAll() {
        for (String owner : byPlayer.keySet()) {
            saveIndex(owner);
        }
        saveCodes();
    }

    private List<BlueprintMeta> forPlayer(String owner) {
        return byPlayer.computeIfAbsent(owner, this::loadIndex);
    }

    private List<BlueprintMeta> loadIndex(String owner) {
        Path file = root.resolve(owner).resolve(INDEX);
        if (!Files.isRegularFile(file)) {
            return new ArrayList<>();
        }
        try {
            List<BlueprintMeta> loaded = GSON.fromJson(Files.readString(file), LIST_TYPE);
            return loaded != null ? new ArrayList<>(loaded) : new ArrayList<>();
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to load blueprint index for {}: {}", owner, e.getMessage());
            return new ArrayList<>();
        }
    }

    private void saveIndex(String owner) {
        Path file = root.resolve(owner).resolve(INDEX);
        try {
            Files.createDirectories(file.getParent());
            AtomicWrite.writeString(file, GSON.toJson(byPlayer.getOrDefault(owner, new ArrayList<>()), LIST_TYPE));
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to save blueprint index for {}: {}", owner, e.getMessage());
        }
    }

    private void loadCodes() {
        Path file = root.resolve(CODES);
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            Map<String, String> loaded = GSON.fromJson(Files.readString(file), CODES_TYPE);
            if (loaded != null) {
                loaded.forEach((k, v) -> {
                    if (k != null && v != null) {
                        codes.put(k, v);
                    }
                });
            }
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to load blueprint codes: {}", e.getMessage());
        }
    }

    private void saveCodes() {
        try {
            AtomicWrite.writeString(root.resolve(CODES), GSON.toJson(codes, CODES_TYPE));
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to save blueprint codes: {}", e.getMessage());
        }
    }

    /** Player data is never hard-deleted: the file moves to <owner>/_deleted/<id>-<millis>.sbp until the purge. */
    void archive(UUID owner, String id, long nowMillis) throws IOException {
        Path source = fileFor(owner.toString(), id);
        if (!Files.exists(source)) {
            return;
        }
        Path target = root.resolve(owner.toString()).resolve(DELETED_DIR).resolve(id + "-" + nowMillis + EXT);
        Files.createDirectories(target.getParent());
        Files.move(source, target, StandardCopyOption.ATOMIC_MOVE);
    }

    /** Removes archived blueprints older than the keep window every few hours, off the tick. */
    public void startDeletedPurge() {
        net.minestom.server.MinecraftServer.getSchedulerManager()
                .buildTask(() -> java.util.concurrent.CompletableFuture.runAsync(
                        () -> purgeDeleted(System.currentTimeMillis()), IO))
                .delay(java.time.Duration.ofMinutes(5))
                .repeat(java.time.Duration.ofHours(12))
                .schedule();
    }

    void purgeDeleted(long nowMillis) {
        if (!Files.isDirectory(root)) {
            return;
        }
        long cutoff = nowMillis - KEEP_DELETED.toMillis();
        try (var owners = Files.list(root)) {
            for (Path ownerDir : (Iterable<Path>) owners::iterator) {
                Path archive = ownerDir.resolve(DELETED_DIR);
                if (!Files.isDirectory(archive)) {
                    continue;
                }
                try (var archived = Files.list(archive)) {
                    for (Path file : (Iterable<Path>) archived::iterator) {
                        String name = file.getFileName().toString();
                        int dash = name.lastIndexOf('-');
                        int dot = name.lastIndexOf('.');
                        if (dash < 0 || dot <= dash) {
                            LOGGER.warn("Keeping archived blueprint {}: no delete time in its name", file);
                            continue;
                        }
                        long deletedAt;
                        try {
                            deletedAt = Long.parseLong(name.substring(dash + 1, dot));
                        } catch (NumberFormatException e) {
                            LOGGER.warn("Keeping archived blueprint {}: no delete time in its name", file);
                            continue;
                        }
                        if (deletedAt < cutoff) {
                            Files.deleteIfExists(file);
                            LOGGER.info("Purged archived blueprint {}", file);
                        }
                    }
                }
            }
        } catch (IOException e) {
            LOGGER.error("Failed to purge archived blueprints under {}", root, e);
        }
    }

    private Path fileFor(String owner, String id) {
        // Defence in depth: this is the one spot an id becomes a path segment, so reject anything that isn't a plain id
        // before it can traverse.
        if (!isValidId(id)) {
            throw new IllegalArgumentException("invalid blueprint id: " + id);
        }
        return root.resolve(owner).resolve(id + EXT);
    }

    private static boolean isValidId(String id) {
        return id != null && !id.isEmpty() && id.chars().allMatch(c ->
                (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '-' || c == '_');
    }

    private static String normalizeCode(String code) {
        return code == null ? "" : code.trim().toUpperCase();
    }

    private static long countNonAir(Clipboard clip) {
        long count = 0;
        for (int i = 0; i < clip.dx; i++) {
            for (int j = 0; j < clip.dy; j++) {
                for (int k = 0; k < clip.dz; k++) {
                    if (!clip.at(i, j, k).isAir()) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    private static String freshId(List<BlueprintMeta> existing) {
        Set<String> used = new HashSet<>();
        for (BlueprintMeta meta : existing) {
            used.add(meta.id());
        }
        String id;
        do {
            id = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        } while (used.contains(id));
        return id;
    }

    private String freshCode() {
        String code;
        do {
            StringBuilder sb = new StringBuilder("BP-");
            for (int i = 0; i < 5; i++) {
                sb.append(CODE_ALPHABET.charAt(ThreadLocalRandom.current().nextInt(CODE_ALPHABET.length())));
            }
            code = sb.toString();
        } while (codes.containsKey(code));
        return code;
    }
}
