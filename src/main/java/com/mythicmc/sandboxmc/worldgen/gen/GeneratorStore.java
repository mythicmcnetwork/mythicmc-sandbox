package com.mythicmc.sandboxmc.worldgen.gen;

import com.mythicmc.sandboxmc.util.AtomicWrite;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * Pretty-printed Gson so the files stay hand-editable. A referenced generator that is missing falls back to
 * defaultGenerator().
 */
public final class GeneratorStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(GeneratorStore.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String EXT = ".jgen";

    private final Path dir;
    private final Map<String, GeneratorDef> byId = new ConcurrentHashMap<>();

    public GeneratorStore(Path dir) {
        this.dir = dir;
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create generators dir " + dir, e);
        }
    }

    public void loadAll() {
        seedBuiltins();
        byId.clear();
        if (Files.isDirectory(dir)) {
            try (Stream<Path> files = Files.list(dir)) {
                files.filter(p -> p.getFileName().toString().endsWith(EXT)).forEach(this::loadOne);
            } catch (IOException e) {
                LOGGER.error("Failed to list generators dir {}: {}", dir, e.getMessage());
            }
        }
        if (!byId.containsKey(BuiltinGenerators.DEFAULT_ID)) {
            // Defensive: a corrupt default file should not leave the server without a generator.
            save(BuiltinGenerators.classic());
        }
        LOGGER.info("Loaded {} generator(s)", byId.size());
    }

    private void loadOne(Path file) {
        try {
            GeneratorDef def = GSON.fromJson(Files.readString(file), GeneratorDef.class);
            if (def != null && def.id != null) {
                byId.put(def.id, def);
            }
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to load generator {}: {}", file, e.getMessage());
        }
    }

    private void seedBuiltins() {
        for (GeneratorDef def : BuiltinGenerators.all()) {
            Path file = dir.resolve(def.id + EXT);
            if (!Files.exists(file)) {
                writeFile(def);
            }
        }
    }

    public void reload() {
        loadAll();
    }

    public GeneratorDef get(String id) {
        if (id == null) {
            return defaultGenerator();
        }
        GeneratorDef def = byId.get(id);
        return def == null ? defaultGenerator() : def;
    }

    public boolean has(String id) {
        return id != null && byId.containsKey(id);
    }

    public GeneratorDef defaultGenerator() {
        GeneratorDef def = byId.get(BuiltinGenerators.DEFAULT_ID);
        if (def != null) {
            return def;
        }
        if (!byId.isEmpty()) {
            return byId.values().iterator().next();
        }
        return BuiltinGenerators.classic();
    }

    public List<GeneratorDef> all() {
        return new ArrayList<>(byId.values());
    }

    public void save(GeneratorDef def) {
        if (def == null || def.id == null) {
            return;
        }
        byId.put(def.id, def);
        writeFile(def);
    }

    /** Callers must refuse the delete while worlds still reference the generator. */
    public boolean delete(String id) {
        if (id == null || byId.remove(id) == null) {
            return false;
        }
        try {
            Files.deleteIfExists(dir.resolve(id + EXT));
        } catch (IOException e) {
            LOGGER.warn("Failed to delete generator file for {}: {}", id, e.getMessage());
        }
        return true;
    }

    public void saveAll() {
        for (GeneratorDef def : byId.values()) {
            writeFile(def);
        }
    }

    private void writeFile(GeneratorDef def) {
        try {
            AtomicWrite.writeString(dir.resolve(def.id + EXT), GSON.toJson(def));
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to save generator {}: {}", def.id, e.getMessage());
        }
    }
}
