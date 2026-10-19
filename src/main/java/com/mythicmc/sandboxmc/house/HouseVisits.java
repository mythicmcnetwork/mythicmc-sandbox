package com.mythicmc.sandboxmc.house;

import com.mythicmc.sandboxmc.text.Msg;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.Semaphore;
import java.util.function.Consumer;

/** Bounded cold loads; only the originating live player session may finish an unchanged visit. */
public final class HouseVisits {
    private static final Semaphore LOADS = new Semaphore(32);
    private static final Map<Player, Object> REQUESTS = new WeakHashMap<>();
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(HouseVisits.class);

    private HouseVisits() { }

    /** Invoke on the player's tick. The completion must recheck the destination's live access policy. */
    public static void prepare(Player player, HouseManager houses, UUID owner, int slot,
                               Consumer<House> completion) {
        Object request = new Object();
        synchronized (REQUESTS) { REQUESTS.put(player, request); }
        Snapshot origin = new Snapshot(player, player.getInstance(), player.getOpenInventory(),
                player.getLastSentTeleportId());
        if (!LOADS.tryAcquire()) {
            synchronized (REQUESTS) { REQUESTS.remove(player, request); }
            reject(player, origin, "<red>Sandboxes are busy loading. Please try again shortly.");
            return;
        }
        try {
            Thread.startVirtualThread(() -> {
                HouseManager.PreparedHouse prepared = null;
                RuntimeException failure = null;
                try {
                    prepared = houses.prepareForJoin(owner, slot, () -> isCurrent(player, request, origin));
                } catch (RuntimeException error) {
                    failure = error;
                    if (!(error instanceof java.util.concurrent.CancellationException))
                        LOG.warn("Could not prepare sandbox {} slot {} for a visit", owner, slot, error);
                } catch (Error fatal) {
                    discard(player, request);
                    LOADS.release();
                    throw fatal;
                }
                var pin = prepared;
                var error = failure;
                var finished = new java.util.concurrent.atomic.AtomicBoolean();
                Runnable finish = () -> {
                    if (!finished.compareAndSet(false, true)) return;
                    discard(player, request);
                    try {
                        if (pin != null) pin.close();
                    } finally {
                        LOADS.release();
                    }
                };
                // A disconnected player's scheduler stops. The global watchdog releases its pin even if disconnect
                // races the scheduling.
                class Delivery implements Runnable {
                    // A frozen source world may stop the player scheduler while they remain online, so delivery is
                    // bounded.
                    final long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(30);
                    boolean scheduled;
                    @Override public void run() {
                        try {
                            if (finished.get()) return;
                            if (System.nanoTime() - deadline >= 0) {
                                if (origin.inventory() != null && isCurrent(player, request, origin))
                                    reject(player, origin, "<red>That sandbox could not be loaded. Please try again shortly.");
                                finish.run();
                                return;
                            }
                            if (!isCurrent(player, request, origin)) {
                                finish.run();
                                return;
                            }
                            if (!scheduled) {
                                scheduled = true;
                                player.scheduler().scheduleNextTick(() -> {
                                    if (finished.get()) return;
                                    try {
                                        if (!isCurrent(player, request, origin)) return;
                                        if (System.nanoTime() - deadline >= 0) {
                                            if (origin.inventory() != null)
                                                reject(player, origin, "<red>That sandbox could not be loaded. Please try again shortly.");
                                            return;
                                        }
                                        House result = pin == null ? null : pin.house();
                                        if (error != null || result == null || houses.loadedHouse(owner, slot) != result
                                                || !result.dataActive()
                                                || !result.instance().isRegistered()) {
                                            reject(player, origin, "<red>That sandbox could not be loaded. Please try again shortly.");
                                            return;
                                        }
                                        completion.accept(result);
                                    } finally { finish.run(); }
                                });
                            }
                            MinecraftServer.getSchedulerManager().scheduleNextTick(this);
                        } catch (RuntimeException | Error schedulingFailed) {
                            finish.run();
                            throw schedulingFailed;
                        }
                    }
                }
                try {
                    MinecraftServer.getSchedulerManager().scheduleNextTick(new Delivery());
                } catch (RuntimeException | Error schedulingFailed) {
                    finish.run();
                    throw schedulingFailed;
                }
            });
        } catch (RuntimeException | Error failedToStart) {
            LOADS.release();
            discard(player, request);
            throw failedToStart;
        }
    }

    private static void reject(Player player, Snapshot origin, String message) {
        if (origin.inventory() != null) com.mythicmc.sandboxmc.sound.Sounds.fail(player);
        Msg.cant(player, message);
    }

    private static boolean isCurrent(Player player, Object request, Snapshot origin) {
        synchronized (REQUESTS) {
            if (REQUESTS.get(player) != request) return false;
        }
        return origin.matches(MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(player.getUuid()),
                player.getInstance(), player.getOpenInventory(), player.getLastSentTeleportId(), player.isOnline());
    }

    private static void discard(Player player, Object request) {
        synchronized (REQUESTS) { REQUESTS.remove(player, request); }
    }

    /** Identity comparisons reject reconnects, world changes and closed/replaced menu requests. */
    record Snapshot(Object session, Object instance, Object inventory, int teleportId) {
        boolean matches(Object currentSession, Object currentInstance, Object currentInventory,
                        int currentTeleportId, boolean online) {
            return online && session == currentSession && instance == currentInstance
                    && inventory == currentInventory && teleportId == currentTeleportId;
        }
    }
}
