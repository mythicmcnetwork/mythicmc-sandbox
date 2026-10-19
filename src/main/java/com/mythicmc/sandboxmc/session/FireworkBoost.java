package com.mythicmc.sandboxmc.session;

import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.metadata.projectile.FireworkRocketMeta;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.player.PlayerUseItemEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.FireworkList;
import net.minestom.server.component.DataComponents;
import net.minestom.server.timer.TaskSchedule;

/**
 * Minestom has no rocket entity or use behaviour. The boost itself is client-side: the client
 * accelerates itself while a firework entity whose shooter metadata points at it lives, so we only
 * spawn the rocket, set the shooter (FireworkRocketMeta.setShooter, the "used for elytra boosting"
 * field, not a projectile owner) and remove it at burn-out. A server-side velocity would double the
 * acceleration.
 */
public final class FireworkBoost {

    /**
     * Vanilla is 10 * duration plus a random tail that only jitters the end; a flat lifetime is
     * reproducible.
     */
    private static final int TICKS_PER_FLIGHT_DURATION = 10;

    /** Matches vanilla's default. */
    private static final int DEFAULT_FLIGHT_DURATION = 1;

    private FireworkBoost() {
    }

    public static void register() {
        GlobalEventHandler events = MinecraftServer.getGlobalEventHandler();

        events.addListener(PlayerUseItemEvent.class, event -> {
            Player player = event.getPlayer();
            ItemStack item = event.getItemStack();
            if (item.material() != Material.FIREWORK_ROCKET || !player.isFlyingWithElytra()) {
                return;
            }
            Instance instance = player.getInstance();
            if (instance == null) {
                return;
            }
            if (player.getGameMode() != GameMode.CREATIVE) {
                player.setItemInHand(event.getHand(), item.consume(1));
            }
            spawnRocket(instance, player, item);
        });
    }

    /** The entity is what the client watches: removing it ends the boost. */
    private static void spawnRocket(Instance instance, Player player, ItemStack item) {
        Entity rocket = new Entity(EntityType.FIREWORK_ROCKET);
        FireworkRocketMeta meta = (FireworkRocketMeta) rocket.getEntityMeta();
        meta.setFireworkInfo(item);
        meta.setShooter(player);

        rocket.setInstance(instance, player.getPosition()).thenRun(() ->
                MinecraftServer.getSchedulerManager()
                        .buildTask(rocket::remove)
                        .delay(TaskSchedule.tick(lifetimeTicks(item)))
                        .schedule());
    }

    /** A rocket with no component is tier 1. */
    private static int lifetimeTicks(ItemStack item) {
        FireworkList fireworks = item.get(DataComponents.FIREWORKS);
        int flightDuration = fireworks == null ? DEFAULT_FLIGHT_DURATION : fireworks.flightDuration();
        return TICKS_PER_FLIGHT_DURATION * Math.max(flightDuration, DEFAULT_FLIGHT_DURATION);
    }
}
