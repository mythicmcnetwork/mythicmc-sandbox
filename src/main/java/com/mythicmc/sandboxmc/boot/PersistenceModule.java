package com.mythicmc.sandboxmc.boot;

import com.mythicmc.sandboxmc.audit.Audit;
import com.mythicmc.sandboxmc.backup.BackupHooks;
import com.mythicmc.sandboxmc.build.storage.enderchest.EnderChestStorage;
import com.mythicmc.sandboxmc.build.storage.playerdata.gradients.GradientLibrary;
import com.mythicmc.sandboxmc.cinematic.CinematicPlayback;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.particle.ParticleManager;
import com.mythicmc.sandboxmc.perf.ChunkSweeper;
import com.mythicmc.sandboxmc.plot.PlotBoundary;
import com.mythicmc.sandboxmc.profile.PlayerProfiles;
import com.mythicmc.sandboxmc.util.Saves;
import com.mythicmc.sandboxmc.util.AtomicWrite;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.event.instance.RemoveEntityFromInstanceEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.timer.TaskSchedule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Autosave and the shutdown hook walk the same FlushStep list; each step is wrapped in runQuietly so
 * one store throwing cannot skip the rest.
 */
final class PersistenceModule {

    private static final Logger LOGGER = LoggerFactory.getLogger(PersistenceModule.class);
    private static final int BACKUP_SWEEP_HOURS = 24;
    private static final int AUTOSAVE_MINUTES = 5;
    private static java.util.concurrent.CompletableFuture<Void> pendingAutosave =
            java.util.concurrent.CompletableFuture.completedFuture(null);

    private PersistenceModule() {
    }

    static void install(BootContext ctx) {
        List<FlushStep> flushSteps = List.of(
                new FlushStep("stats", ctx.statStore::saveAll),
                new FlushStep("functions", ctx.functionStore::saveAll),
                new FlushStep("schedules", ctx.scheduleStore::saveAll),
                new FlushStep("cinematics", ctx.cinematicStore::saveAll),
                new FlushStep("item behaviours", ctx.itemBehaviours::saveAll),
                new FlushStep("command behaviours", ctx.commandBehaviours::saveAll),
                new FlushStep("block triggers", ctx.blockTriggers::saveAll),
                new FlushStep("presets", ctx.presets::saveAll),
                new FlushStep("dialogues", ctx.dialogueStore::saveAll),
                new FlushStep("guis", ctx.guiStore::saveAll),
                new FlushStep("components", ctx.componentStore::saveAll),
                new FlushStep("particle trails", ctx.particleStore::saveAll),
                new FlushStep("ender chests", EnderChestStorage::saveAll),
                new FlushStep("gradient libraries", GradientLibrary::saveAll),
                // Also flushed here so a crash does not cost online players their plot inventories.
                new FlushStep("plot inventories", () -> {
                    PlotBoundary.bankOnline(MinecraftServer.getConnectionManager().getOnlinePlayers());
                    ctx.plotInventories.flushAll();
                }),
                new FlushStep("blueprints", ctx.blueprints::saveAll),
                new FlushStep("decorations", ctx.decorations::saveAll),
                new FlushStep("worlds", ctx.worlds::saveAll),
                new FlushStep("generators", ctx.generators::saveAll),
                new FlushStep("stars", () -> { if (ctx.starStore != null) ctx.starStore.save(); }),
                new FlushStep("mail", ctx.mail::flush));

        HouseManager houses = ctx.houses;
        PlayerProfiles profiles = ctx.profiles;
        BackupHooks backups = ctx.backups;

        // Capture on the tick, hand immutable bytes to the ordered writer; backups wait for both
        // sidecars and chunks.
        MinecraftServer.getSchedulerManager()
                .buildTask(() -> {
                    recordPositions(houses);
                    autosave(profiles, flushSteps, backups);
                })
                .delay(TaskSchedule.minutes(AUTOSAVE_MINUTES))
                .repeat(TaskSchedule.minutes(AUTOSAVE_MINUTES))
                .schedule();

        // A plot nobody visits never saves, so only this sweep gives it a recovery point. Off tick.
        MinecraftServer.getSchedulerManager()
                .buildTask(backups::daily)
                .delay(TaskSchedule.hours(1))
                .repeat(TaskSchedule.hours(BACKUP_SWEEP_HOURS))
                .schedule();

        // The house evictor is the coarser: it takes the whole world, so the chunk sweep never sees an
        // empty plot.
        houses.startIdleEviction();
        ChunkSweeper.start();

        houses.startDeletedPurge();

        // Save when the last player leaves (disconnect or hop): an empty plot is not touched until
        // someone returns.
        ctx.events.addListener(RemoveEntityFromInstanceEvent.class, event -> {
            if (!(event.getEntity() instanceof Player leaving)) {
                return;
            }
            Instance instance = event.getInstance();
            // The leaving player may still be listed, so ask whether anyone else remains.
            boolean stillOccupied = instance.getPlayers().stream().anyMatch(p -> !p.equals(leaving));
            if (stillOccupied) {
                return;
            }
            House house = houses.byInstance(instance);
            if (house != null) {
                runQuietly("save emptied house", () -> backups.onEmptied(house, house.autosave()));
            }
        });

        MinecraftServer.getSchedulerManager().buildShutdownTask(() -> {
            runQuietly("drain autosave writes", AtomicWrite::drain);
            // Stop the trail scheduler first so no emit pass touches an instance mid-save.
            runQuietly("stop particles", ParticleManager::stop);
            // End cinematics BEFORE profiles are written: a cinematic holds the player in spectator at
            // the camera.
            runQuietly("end cinematics", CinematicPlayback::stopAll);
            // disconnect won't fire on a hard stop.
            runQuietly("save online profiles",
                    () -> profiles.saveAllOnline(MinecraftServer.getConnectionManager().getOnlinePlayers()));
            runQuietly("record player positions", () -> recordPositions(houses));
            // Blocks on each house's chunk write: the process is exiting.
            runQuietly("save houses", houses::saveAll);
            // Inline: queued work on a daemon thread is dropped as the JVM exits.
            runQuietly("backup houses", backups::onShutdown);
            for (FlushStep step : flushSteps) {
                runQuietly("save " + step.name(), step.flush());
            }
            runQuietly("shutdown audit log", Audit::shutdown);
        });
    }

    private record FlushStep(String name, Runnable flush) {
    }

    private static void autosave(PlayerProfiles profiles, List<FlushStep> steps, BackupHooks backups) {
        if (!pendingAutosave.isDone()) {
            LOGGER.warn("Previous autosave is still writing; deferring this pass");
            return;
        }
        long startNanos = System.nanoTime();
        var stores = AtomicWrite.async(() -> {
            runQuietly("autosave online profiles",
                    () -> profiles.saveAllOnline(MinecraftServer.getConnectionManager().getOnlinePlayers()));
            for (FlushStep step : steps) {
                runQuietly("autosave " + step.name(), step.flush());
            }
        });
        // Replaces plain autosaveAll so a plot is never saved twice per pass.
        var houses = Saves.value("autosave houses", backups::afterAutosave,
                java.util.concurrent.CompletableFuture.<Void>completedFuture(null));
        pendingAutosave = java.util.concurrent.CompletableFuture.allOf(stores, houses);
        LOGGER.info("Autosave snapshots captured in {} ms", (System.nanoTime() - startNanos) / 1_000_000);
        pendingAutosave.whenComplete((ignored, error) -> {
            if (error != null) LOGGER.error("Autosave disk writes failed", error);
            else LOGGER.info("Autosave persisted in {} ms", (System.nanoTime() - startNanos) / 1_000_000);
        });
    }

    /** A stop fires no disconnect, so online players' spots are taken before the house saves write them. */
    private static void recordPositions(HouseManager houses) {
        for (Player player : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
            House house = houses.byInstance(player.getInstance());
            if (house != null) {
                house.recordLeaving(player);
            }
        }
    }

    private static void runQuietly(String what, Runnable step) {
        Saves.step(what, step);
    }
}
