package com.mythicmc.sandboxmc.worldgen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.mythicmc.sandboxmc.util.AtomicWrite;
import com.mythicmc.sandboxmc.worldedit.Clipboard;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Layout under data/players/decorations/: <owner-uuid>/index.json (the player's manifest list, newest last) and
 * <owner-uuid>/<id>.sdec. The index copies each manifest so the menu lists a page without reading a body. Mutations
 * write through; saveAll is a shutdown backstop.
 */
public final class DecorationStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(DecorationStore.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type LIST_TYPE = new TypeToken<List<DecorationManifest>>() {}.getType();

    private static final String INDEX = "index.json";
    private static final String EXT = ".sdec";

    public static final int MAX_DECORATIONS = 2_000;

    private final Path root;
    private final Map<String, List<DecorationManifest>> byPlayer = new ConcurrentHashMap<>();

    public DecorationStore(Path root) {
        this.root = root;
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create decorations dir " + root, e);
        }
    }

    public synchronized List<DecorationManifest> list(UUID owner) {
        return new ArrayList<>(forPlayer(owner.toString()));
    }

    public synchronized int count(UUID owner) {
        return forPlayer(owner.toString()).size();
    }

    public synchronized boolean atMax(UUID owner) {
        return forPlayer(owner.toString()).size() >= MAX_DECORATIONS;
    }

    public synchronized DecorationManifest get(UUID owner, String id) {
        for (DecorationManifest meta : forPlayer(owner.toString())) {
            if (meta.id.equals(id)) {
                return meta;
            }
        }
        return null;
    }

    public synchronized Decoration load(UUID owner, String id) {
        try {
            return DecorationIO.read(fileFor(owner.toString(), id));
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to read decoration {}/{}: {}", owner, id, e.getMessage());
            return null;
        }
    }

    public synchronized Decoration create(UUID owner, String ownerName, String name,
                                          Clipboard blocks, DecorationBundle bundle) {
        List<DecorationManifest> list = forPlayer(owner.toString());
        if (list.size() >= MAX_DECORATIONS) {
            return null;
        }
        DecorationManifest manifest = new DecorationManifest();
        manifest.id = freshId(list);
        manifest.name = name;
        manifest.authorUuid = owner.toString();
        manifest.authorName = ownerName;
        manifest.createdMillis = System.currentTimeMillis();
        manifest.dx = blocks.dx;
        manifest.dy = blocks.dy;
        manifest.dz = blocks.dz;
        manifest.ox = blocks.ox;
        manifest.oy = blocks.oy;
        manifest.oz = blocks.oz;

        Decoration deco = new Decoration(manifest, blocks, bundle);
        try {
            DecorationIO.write(fileFor(owner.toString(), manifest.id), deco);
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to write decoration {}/{}: {}", owner, manifest.id, e.getMessage());
            return null;
        }
        list.add(manifest);
        saveIndex(owner.toString());
        return deco;
    }

    public synchronized boolean save(UUID owner, Decoration deco) {
        List<DecorationManifest> list = forPlayer(owner.toString());
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id.equals(deco.manifest.id)) {
                try {
                    DecorationIO.write(fileFor(owner.toString(), deco.manifest.id), deco);
                } catch (IOException | RuntimeException e) {
                    LOGGER.error("Failed to save decoration {}/{}: {}",
                            owner, deco.manifest.id, e.getMessage());
                    return false;
                }
                list.set(i, deco.manifest);
                saveIndex(owner.toString());
                return true;
            }
        }
        return false;
    }

    public synchronized boolean rename(UUID owner, String id, String newName) {
        Decoration deco = load(owner, id);
        if (deco == null) {
            return false;
        }
        deco.manifest.name = newName;
        return save(owner, deco);
    }

    public synchronized boolean delete(UUID owner, String id) {
        List<DecorationManifest> list = forPlayer(owner.toString());
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id.equals(id)) {
                list.remove(i);
                try {
                    Files.deleteIfExists(fileFor(owner.toString(), id));
                } catch (IOException e) {
                    LOGGER.warn("Failed to delete decoration file {}/{}: {}", owner, id, e.getMessage());
                }
                saveIndex(owner.toString());
                return true;
            }
        }
        return false;
    }

    public synchronized void saveAll() {
        for (String owner : byPlayer.keySet()) {
            saveIndex(owner);
        }
    }

    private List<DecorationManifest> forPlayer(String owner) {
        return byPlayer.computeIfAbsent(owner, this::loadIndex);
    }

    private List<DecorationManifest> loadIndex(String owner) {
        Path file = root.resolve(owner).resolve(INDEX);
        if (!Files.isRegularFile(file)) {
            return new ArrayList<>();
        }
        try {
            List<DecorationManifest> loaded = GSON.fromJson(Files.readString(file), LIST_TYPE);
            return loaded != null ? new ArrayList<>(loaded) : new ArrayList<>();
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to load decoration index for {}: {}", owner, e.getMessage());
            return new ArrayList<>();
        }
    }

    private void saveIndex(String owner) {
        Path file = root.resolve(owner).resolve(INDEX);
        try {
            Files.createDirectories(file.getParent());
            AtomicWrite.writeString(file, GSON.toJson(byPlayer.getOrDefault(owner, new ArrayList<>()), LIST_TYPE));
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to save decoration index for {}: {}", owner, e.getMessage());
        }
    }

    private Path fileFor(String owner, String id) {
        // Defence in depth: ids are server-generated and only ever chosen from menus, but this is the one
        // spot an id becomes a path segment, so reject anything that isn't a plain id (no '.', '/' or '\')
        // before it can traverse out of the data dir.
        if (!isValidId(id)) {
            throw new IllegalArgumentException("invalid decoration id: " + id);
        }
        return root.resolve(owner).resolve(id + EXT);
    }

    private static boolean isValidId(String id) {
        return id != null && !id.isEmpty() && id.chars().allMatch(c ->
                (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '-' || c == '_');
    }

    private static String freshId(List<DecorationManifest> existing) {
        Set<String> used = new HashSet<>();
        for (DecorationManifest meta : existing) {
            used.add(meta.id);
        }
        String id;
        do {
            id = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        } while (used.contains(id));
        return id;
    }
}
