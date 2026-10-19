package com.mythicmc.sandboxmc.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Moves a house and its separately stored engine data together; failed moves are rolled back. */
public final class HouseDataArchive {
    public interface Store {
        Path file(String key);
        void flushForArchive(String key) throws IOException;
        void forget(String key);
    }

    private record Entry(Store store, Consumer<String> onArchived) { }
    private record Move(Path from, Path to) { }
    private final List<Entry> stores = new ArrayList<>();

    public void register(Store store, Consumer<String> onArchived) {
        stores.add(new Entry(store, onArchived));
    }

    public void archive(String key, Path world, Path target, Runnable committed) throws IOException {
        locked(0, key, world, target, committed);
    }

    private void locked(int index, String key, Path world, Path target, Runnable committed) throws IOException {
        if (index < stores.size()) {
            synchronized (stores.get(index).store()) {
                locked(index + 1, key, world, target, committed);
            }
            return;
        }
        AtomicWrite.drain();
        for (Entry entry : stores) entry.store().flushForArchive(key);
        List<Move> moved = new ArrayList<>();
        try {
            Files.createDirectories(target.getParent());
            move(world, target, moved);
            Path engine = target.resolve("engine-data");
            for (Entry entry : stores) {
                Path source = entry.store().file(key);
                if (Files.notExists(source)) continue;
                Files.createDirectories(engine);
                move(source, engine.resolve(source.getParent().getFileName() + ".json"), moved);
            }
        } catch (IOException | RuntimeException failure) {
            IOException error = new IOException("Could not archive house " + key, failure);
            for (Move move : moved.reversed()) {
                try {
                    Files.move(move.to(), move.from());
                } catch (IOException | RuntimeException rollback) {
                    error.addSuppressed(rollback);
                }
            }
            // Suppressed exceptions signal an incomplete rollback: the caller must keep the slot closed.
            throw error;
        }
        // Revoke old House handles before exposing the now-empty caches to other threads.
        committed.run();
        for (Entry entry : stores) {
            entry.store().forget(key);
            entry.onArchived().accept(key);
        }
    }

    private static void move(Path from, Path to, List<Move> moved) throws IOException {
        Files.move(from, to);
        moved.add(new Move(from, to));
    }
}
