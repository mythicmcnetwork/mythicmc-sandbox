package com.mythicmc.sandboxmc.backup;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mythicmc.sandboxmc.util.AtomicWrite;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Snapshot and restore a plot directory; all methods block on IO, call off the tick. Layout under the
 * backup root: objects/<aa>/<sha256> (every distinct file) and manifests/<owner-
 * uuid>/<slot>/<millis>-<reason>.json. Callers must hang snapshots off a completed save (this class
 * cannot enforce it). restore() never restores in place: it snapshots the current state as
 * PRE_RESTORE, stages into a sibling directory, verifies, then swaps. There is no method that deletes
 * an object or manifest.
 */
public final class BackupService {

    private static final Logger LOGGER = LoggerFactory.getLogger(BackupService.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    /** Transient files, never part of a plot's state. */
    private static final List<String> SKIP_SUFFIXES = List.of(".tmp", ".lock");

    private final Path root;
    private final ObjectStore objects;

    public BackupService(Path root) {
        this.root = root;
        this.objects = new ObjectStore(root.resolve("objects"));
    }

    public ObjectStore objects() {
        return objects;
    }

    /**
     * nowMillis is passed in so tick callers and tests agree on time. Returns null when the plot
     * directory does not exist yet.
     */
    public BackupManifest snapshot(Path plotDir, UUID owner, int slot, BackupReason reason, long nowMillis)
            throws IOException {
        if (!Files.isDirectory(plotDir)) {
            return null;
        }
        Map<String, String> files = new LinkedHashMap<>();
        long totalBytes = 0;
        try (Stream<Path> walk = Files.walk(plotDir)) {
            for (Path file : walk.filter(Files::isRegularFile).sorted().toList()) {
                String relative = plotDir.relativize(file).toString();
                if (skip(relative)) {
                    continue;
                }
                files.put(relative, objects.put(file));
                totalBytes += Files.size(file);
            }
        }
        BackupManifest manifest = new BackupManifest(
                BackupManifest.VERSION, owner, slot, reason, nowMillis, files, totalBytes);
        writeManifest(manifest);
        LOGGER.info("Backed up {}/{} ({}): {} file(s), {} bytes", owner, slot, reason.id(), files.size(), totalBytes);
        return manifest;
    }

    public List<BackupManifest> list(UUID owner, int slot) throws IOException {
        Path dir = manifestDir(owner, slot);
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        List<BackupManifest> found = new ArrayList<>();
        try (Stream<Path> files = Files.list(dir)) {
            for (Path file : files.filter(p -> p.getFileName().toString().endsWith(".json")).toList()) {
                BackupManifest manifest = readManifest(file);
                if (manifest != null) {
                    found.add(manifest);
                }
            }
        }
        found.sort(Comparator.comparingLong(BackupManifest::createdAt).reversed());
        return found;
    }

    public BackupManifest find(UUID owner, int slot, String id) throws IOException {
        Path file = manifestDir(owner, slot).resolve(id + ".json");
        return Files.exists(file) ? readManifest(file) : null;
    }

    /**
     * Every object the manifest names must be present and read back as its own hash. Returns the plot-
     * relative paths that are missing or corrupt; empty means restorable.
     */
    public List<String> verify(BackupManifest manifest) {
        List<String> broken = new ArrayList<>();
        manifest.files().forEach((path, hash) -> {
            if (!objects.verify(hash)) {
                broken.add(path);
            }
        });
        return broken;
    }

    /**
     * Order is the point: verify, snapshot what is there, stage into a sibling directory, then swap.
     * Throws IOException if the snapshot does not verify or staging fails; the live plot is untouched.
     */
    public void restore(Path plotDir, BackupManifest manifest, long nowMillis) throws IOException {
        List<String> broken = verify(manifest);
        if (!broken.isEmpty()) {
            throw new IOException("refusing to restore " + manifest.id() + ": " + broken.size()
                    + " object(s) missing or corrupt, first is " + broken.get(0));
        }
        // Whatever is on disk becomes recoverable before we replace it.
        snapshot(plotDir, manifest.owner(), manifest.slot(), BackupReason.PRE_RESTORE, nowMillis);

        Path staging = plotDir.resolveSibling(plotDir.getFileName() + ".restoring");
        deleteTree(staging);
        Files.createDirectories(staging);
        try {
            for (Map.Entry<String, String> entry : manifest.files().entrySet()) {
                objects.copyTo(entry.getValue(), staging.resolve(entry.getKey()));
            }
        } catch (IOException e) {
            deleteTree(staging);
            throw new IOException("restore staging failed, live plot untouched: " + e.getMessage(), e);
        }

        // The old directory is moved aside, then removed, so an interruption leaves one of the two
        // intact.
        Path retired = plotDir.resolveSibling(plotDir.getFileName() + ".replaced-" + nowMillis);
        if (Files.exists(plotDir)) {
            Files.move(plotDir, retired);
        }
        try {
            Files.move(staging, plotDir);
        } catch (IOException e) {
            if (Files.exists(retired)) {
                Files.move(retired, plotDir);
            }
            throw new IOException("restore swap failed, original plot put back: " + e.getMessage(), e);
        }
        deleteTree(retired);
        LOGGER.info("Restored {}/{} from snapshot {} ({} files)",
                manifest.owner(), manifest.slot(), manifest.id(), manifest.files().size());
    }

    private boolean skip(String relative) {
        return SKIP_SUFFIXES.stream().anyMatch(relative::endsWith);
    }

    private Path manifestDir(UUID owner, int slot) {
        return root.resolve("manifests").resolve(owner.toString()).resolve(Integer.toString(slot));
    }

    private void writeManifest(BackupManifest manifest) throws IOException {
        Path dir = manifestDir(manifest.owner(), manifest.slot());
        Files.createDirectories(dir);
        JsonObject json = new JsonObject();
        json.addProperty("version", manifest.version());
        json.addProperty("owner", manifest.owner().toString());
        json.addProperty("slot", manifest.slot());
        json.addProperty("reason", manifest.reason().id());
        json.addProperty("createdAt", manifest.createdAt());
        json.addProperty("totalBytes", manifest.totalBytes());
        JsonObject files = new JsonObject();
        manifest.files().forEach(files::addProperty);
        json.add("files", files);
        AtomicWrite.writeString(dir.resolve(manifest.id() + ".json"), GSON.toJson(json));
    }

    private BackupManifest readManifest(Path file) {
        try {
            JsonObject json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            BackupReason reason = BackupReason.byId(json.get("reason").getAsString());
            if (reason == null) {
                // Written by a build that knew a reason this one does not; keep it listed rather than
                // hide a snapshot.
                reason = BackupReason.MANUAL;
            }
            Map<String, String> files = new LinkedHashMap<>();
            json.getAsJsonObject("files").entrySet()
                    .forEach(e -> files.put(e.getKey(), e.getValue().getAsString()));
            return new BackupManifest(
                    json.get("version").getAsInt(),
                    UUID.fromString(json.get("owner").getAsString()),
                    json.get("slot").getAsInt(),
                    reason,
                    json.get("createdAt").getAsLong(),
                    files,
                    json.has("totalBytes") ? json.get("totalBytes").getAsLong() : 0);
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Unreadable backup manifest {}: {}", file, e.getMessage());
            return null;
        }
    }

    private static void deleteTree(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(p);
            }
        }
    }
}
