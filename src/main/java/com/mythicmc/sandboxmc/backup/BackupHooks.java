package com.mythicmc.sandboxmc.backup;

import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

/**
 * Knows WHEN a snapshot is safe. Snapshots happen after a save completed (never on their own timer)
 * and off the tick, on this class's single thread, which also serialises passes so two never write the
 * same manifest.
 */
public final class BackupHooks {

    private static final Logger LOGGER = LoggerFactory.getLogger(BackupHooks.class);

    private final BackupService service;
    private final HouseManager houses;
    private final Path housesRoot;
    private final ExecutorService io = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "backup-io");
        t.setDaemon(true);
        return t;
    });

    public BackupHooks(BackupService service, HouseManager houses, Path housesRoot) {
        this.service = service;
        this.houses = houses;
        this.housesRoot = housesRoot;
    }

    public void awaitQuiescence() {
        io.shutdown();
        try {
            if (!io.awaitTermination(60, TimeUnit.SECONDS)) throw new IllegalStateException("Backup writes did not quiesce");
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt(); throw new IllegalStateException("Interrupted waiting for backups", interrupted);
        }
    }

    public BackupService service() {
        return service;
    }

    /**
     * Every loaded plot, not only edited ones (no dirty tracking yet); affordable because the store is
     * content-addressed.
     */
    public CompletableFuture<Void> afterAutosave() {
        var saves = new java.util.ArrayList<CompletableFuture<Void>>();
        for (House house : houses.loadedHouses()) {
            CompletableFuture<Void> save = house.autosave();
            saves.add(save);
            snapshotWhenSettled(house, save, BackupReason.AUTOSAVE);
        }
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    public void onEmptied(House house, CompletableFuture<Void> save) {
        snapshotWhenSettled(house, save, BackupReason.EMPTIED);
    }

    public void beforeRiskyChange(House house, BackupReason reason) {
        try {
            // Synchronous on purpose: the caller is about to destroy the state being captured.
            house.autosave().get(30, TimeUnit.SECONDS);
            snapshot(house.owner(), house.slot(), plotDir(house.owner(), house.slot()), reason);
        } catch (Exception e) {
            LOGGER.error("Pre-change backup of {}/{} failed ({}), the change was NOT blocked",
                    house.owner(), house.slot(), e.toString());
        }
    }

    /** The only trigger that reaches plots nobody has loaded: every other hook fires off a save. */
    public void daily() {
        io.execute(() -> {
            int taken = 0;
            try (Stream<Path> owners = Files.list(housesRoot)) {
                for (Path ownerDir : owners.filter(Files::isDirectory).toList()) {
                    UUID owner;
                    try {
                        owner = UUID.fromString(ownerDir.getFileName().toString());
                    } catch (IllegalArgumentException notAPlotOwner) {
                        continue;
                    }
                    try (Stream<Path> slots = Files.list(ownerDir)) {
                        for (Path slotDir : slots.filter(Files::isDirectory).toList()) {
                            int slot;
                            try {
                                slot = Integer.parseInt(slotDir.getFileName().toString());
                            } catch (NumberFormatException notASlot) {
                                continue;
                            }
                            if (snapshot(owner, slot, slotDir, BackupReason.DAILY) != null) {
                                taken++;
                            }
                        }
                    }
                }
            } catch (IOException e) {
                LOGGER.error("Daily backup sweep failed partway: {}", e.getMessage());
            }
            LOGGER.info("Daily backup sweep: {} plot(s) snapshotted", taken);
        });
    }

    /** Inline, not on the io thread: a daemon thread's queued work is discarded at exit. */
    public void onShutdown() {
        io.shutdown();
        for (House house : houses.loadedHouses()) {
            snapshot(house.owner(), house.slot(), plotDir(house.owner(), house.slot()), BackupReason.SHUTDOWN);
        }
    }

    public CompletableFuture<BackupManifest> manual(UUID owner, int slot) {
        return CompletableFuture.supplyAsync(
                () -> snapshot(owner, slot, plotDir(owner, slot), BackupReason.MANUAL), io);
    }

    public Path plotDir(UUID owner, int slot) {
        return housesRoot.resolve(owner.toString()).resolve(Integer.toString(slot));
    }

    /** A failed save means no snapshot, by design. */
    private void snapshotWhenSettled(House house, CompletableFuture<Void> save, BackupReason reason) {
        UUID owner = house.owner();
        int slot = house.slot();
        save.whenComplete((ignored, error) -> {
            if (error != null) {
                LOGGER.warn("Not backing up {}/{}: its save failed ({})", owner, slot, error.toString());
                return;
            }
            if (!io.isShutdown()) {
                io.execute(() -> snapshot(owner, slot, plotDir(owner, slot), reason));
            }
        });
    }

    /** Every failure contained: a backup must never break a save path. */
    private BackupManifest snapshot(UUID owner, int slot, Path dir, BackupReason reason) {
        try {
            return service.snapshot(dir, owner, slot, reason, System.currentTimeMillis());
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Backup of {}/{} ({}) failed: {}", owner, slot, reason.id(), e.toString());
            return null;
        }
    }
}
