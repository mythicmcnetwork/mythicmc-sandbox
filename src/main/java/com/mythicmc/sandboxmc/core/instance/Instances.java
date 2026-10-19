package com.mythicmc.sandboxmc.core.instance;

import net.kyori.adventure.text.Component;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.timer.Task;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Safe instance teardown. {@code unregisterInstance} throws with players inside and leaves entities
 * behind, so this removes stragglers, waits until the world is empty, despawns what is left, and only
 * then unregisters. It does not save: save before calling.
 */
public final class Instances {

    private static final Logger LOGGER = LoggerFactory.getLogger(Instances.class);
    private static final Duration RETIRE_INTERVAL = Duration.ofMillis(250);

    private Instances() {
    }

    /** Unload {@code instance}, then run {@code onUnloaded} on the tick thread. Null is a no-op. */
    public static void unload(Instance instance, Runnable onUnloaded) {
        if (instance == null || !instance.isRegistered()) {
            if (onUnloaded != null) onUnloaded.run();
            return;
        }
        // No other world to send them to: a straggler is disconnected and rejoins.
        for (Player player : List.copyOf(instance.getPlayers())) {
            player.kick(Component.text("This sandbox was unloaded. Please rejoin."));
        }
        AtomicBoolean released = new AtomicBoolean();
        AtomicReference<Task> task = new AtomicReference<>();
        task.set(MinecraftServer.getSchedulerManager().buildTask(() -> {
            if (!instance.getPlayers().isEmpty() || !released.compareAndSet(false, true)) {
                return;
            }
            for (Entity entity : List.copyOf(instance.getEntities())) {
                entity.remove();
            }
            MinecraftServer.getInstanceManager().unregisterInstance(instance);
            LOGGER.debug("Released instance {}", instance.getUuid());
            Task running = task.get();
            if (running != null) running.cancel();
            if (onUnloaded != null) onUnloaded.run();
        }).delay(RETIRE_INTERVAL).repeat(RETIRE_INTERVAL).schedule());
    }
}
