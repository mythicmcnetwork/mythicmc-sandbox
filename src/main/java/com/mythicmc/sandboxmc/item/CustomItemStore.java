package com.mythicmc.sandboxmc.item;

import net.kyori.adventure.nbt.BinaryTagIO;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.tag.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * Disk-backed store of saved custom items keyed by an incrementing id, one gzipped-NBT file per id ({@code <id>.nbt}) so every data component round-trips. Mutating calls persist immediately.
 */
public final class CustomItemStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(CustomItemStore.class);
    private static final BinaryTagIO.Compression GZIP = BinaryTagIO.Compression.GZIP;
    private static final String EXT = ".nbt";
    private static final String DELETED_DIR = "_deleted";
    private static final java.time.Duration KEEP_DELETED =
            java.time.Duration.ofDays(com.mythicmc.sandboxmc.core.config.Env.getInt("SANDBOX_DELETED_KEEP_DAYS", 30));

    /**
     * The id stamped into every saved stack so a held custom item traces back to its stored id and {@link ItemBehaviourStore} rules.
     */
    public static final Tag<Integer> ID_TAG = Tag.Integer("sandbox_item_id");

    public static int idOf(ItemStack stack) {
        if (stack == null) {
            return -1;
        }
        Integer id = stack.getTag(ID_TAG);
        return id == null ? -1 : id;
    }

    private final Path dir;
    private final NavigableMap<Integer, ItemStack> items = new TreeMap<>();
    private int nextId = 1;

    public CustomItemStore(Path dir) {
        this.dir = dir;
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create custom-item dir " + dir, e);
        }
        load();
        purgeDeleted(System.currentTimeMillis());
    }

    private void load() {
        try (Stream<Path> files = Files.list(dir)) {
            files.filter(p -> p.getFileName().toString().endsWith(EXT)).forEach(this::loadOne);
        } catch (IOException e) {
            LOGGER.warn("Could not list custom items in {}: {}", dir, e.getMessage());
        }
        LOGGER.info("Loaded {} custom item(s) from {}", items.size(), dir);
    }

    private void loadOne(Path file) {
        String name = file.getFileName().toString();
        int id;
        try {
            id = Integer.parseInt(name.substring(0, name.length() - EXT.length()));
        } catch (NumberFormatException e) {
            return;
        }
        try {
            CompoundBinaryTag nbt = BinaryTagIO.reader().read(file, GZIP);
            items.put(id, ItemStack.fromItemNBT(nbt));
            nextId = Math.max(nextId, id + 1);
        } catch (IOException e) {
            LOGGER.warn("Failed to read custom item {}: {}", file, e.getMessage());
        }
    }

    public synchronized int create() {
        int id = nextId++;
        save(id, ItemStack.of(Material.STONE));
        return id;
    }

    public synchronized ItemStack get(int id) {
        return items.get(id);
    }

    public synchronized boolean exists(int id) {
        return items.containsKey(id);
    }

    public synchronized List<Integer> ids() {
        return new ArrayList<>(items.keySet());
    }

    public synchronized void save(int id, ItemStack stack) {
        ItemStack tagged = stack.withTag(ID_TAG, id);
        items.put(id, tagged);
        try {
            BinaryTagIO.writer().write(tagged.toItemNBT(), file(id), GZIP);
        } catch (IOException e) {
            LOGGER.warn("Failed to save custom item {}: {}", id, e.getMessage());
        }
    }

    public synchronized void delete(int id) {
        items.remove(id);
        try {
            archive(id, System.currentTimeMillis());
        } catch (IOException e) {
            LOGGER.warn("Failed to delete custom item {}: {}", id, e.getMessage());
        }
    }

    /** Player data is never hard-deleted: the file moves to _deleted/<id>-<millis>.nbt until the purge. */
    void archive(int id, long nowMillis) throws IOException {
        Path source = file(id);
        if (!Files.exists(source)) {
            return;
        }
        Path target = dir.resolve(DELETED_DIR).resolve(id + "-" + nowMillis + EXT);
        Files.createDirectories(target.getParent());
        Files.move(source, target, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
    }

    /** Runs when the house loads: removes archived items older than the keep window. */
    void purgeDeleted(long nowMillis) {
        Path archive = dir.resolve(DELETED_DIR);
        if (!Files.isDirectory(archive)) {
            return;
        }
        long cutoff = nowMillis - KEEP_DELETED.toMillis();
        try (Stream<Path> archived = Files.list(archive)) {
            for (Path file : (Iterable<Path>) archived::iterator) {
                String name = file.getFileName().toString();
                int dash = name.lastIndexOf('-');
                int dot = name.lastIndexOf('.');
                long deletedAt;
                try {
                    deletedAt = dash < 0 || dot <= dash ? -1 : Long.parseLong(name.substring(dash + 1, dot));
                } catch (NumberFormatException e) {
                    deletedAt = -1;
                }
                if (deletedAt < 0) {
                    LOGGER.warn("Keeping archived custom item {}: no delete time in its name", file);
                } else if (deletedAt < cutoff) {
                    Files.deleteIfExists(file);
                    LOGGER.info("Purged archived custom item {}", file);
                }
            }
        } catch (IOException e) {
            LOGGER.error("Failed to purge archived custom items under {}", archive, e);
        }
    }

    private Path file(int id) {
        return dir.resolve(id + EXT);
    }
}
