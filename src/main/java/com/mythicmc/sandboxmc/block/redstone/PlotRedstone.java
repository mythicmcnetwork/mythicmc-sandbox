package com.mythicmc.sandboxmc.block.redstone;

import com.mythicmc.sandboxmc.blocktrigger.BlockTriggerRuntime;
import com.mythicmc.sandboxmc.bounds.WorldBoundsService;
import com.mythicmc.sandboxmc.house.House;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Point;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.LivingEntity;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/**
 * One instance's redstone, ticked from its InstanceTickEvent. Block updates, chunk loads and clicks can arrive on
 * other threads, so they only queue; the network itself is touched on the tick alone. Buttons, levers and plates
 * always click; circuits, pistons and powered doors run only while {@code circuits} allows. Ported from Arcade
 * {@code RoundRedstone}, without TNT.
 */
public final class PlotRedstone {
    private static final Logger LOGGER = LoggerFactory.getLogger(PlotRedstone.class);
    private static final int PLATE_RELEASE_TICKS = 10;
    private static final BoundingBox PLATE = new BoundingBox(.875, .25, .875);
    private record Unload(int chunkX, int chunkZ) {}

    private final Instance instance;
    private final House house;
    private final BooleanSupplier awake;
    private final BooleanSupplier circuits;
    private final PowerNet network;
    private final Pistons pistons;
    private final Queue<Object> inbox = new ConcurrentLinkedQueue<>();
    private final Set<BlockVec> plates = new HashSet<>();
    private final Set<BlockVec> mechanisms = new HashSet<>();
    private final Map<BlockVec, Integer> releases = new ConcurrentHashMap<>();
    private final Map<BlockVec, Player> pressers = new ConcurrentHashMap<>();
    private final Map<BlockVec, Integer> plateHeld = new HashMap<>();
    private final Map<BlockVec, Boolean> lastOn = new HashMap<>();
    private volatile int ticks;
    private boolean wasRunning;
    private boolean reportedCap;

    /** {@code house} is null outside a sandbox: clicks still work, and no block trigger can be wired there. */
    public PlotRedstone(Instance instance, House house, BooleanSupplier awake, BooleanSupplier circuits) {
        this.instance = instance; this.house = house; this.awake = awake; this.circuits = circuits;
        Predicate<Point> inside = p -> WorldBoundsService.allowsBlock(instance, p.blockX(), p.blockY(), p.blockZ());
        network = new PowerNet(instance, inside);
        pistons = new Pistons(network, inside);
    }

    void changed(BlockVec p) { inbox.add(p); }
    void unloaded(int chunkX, int chunkZ) { inbox.add(new Unload(chunkX, chunkZ)); }

    static boolean clickable(Block b) {
        return b.compare(Block.LEVER) || b.key().value().endsWith("_button") || b.compare(Block.REPEATER);
    }

    /** A click on a lever, button or repeater. The caller has checked the click is allowed. */
    void click(Player player, BlockVec p, Block b) {
        if (b.compare(Block.LEVER)) {
            boolean on = !PowerNet.powered(b);
            instance.setBlock(p, b.withProperty("powered", Boolean.toString(on)));
            Clicks.lever(instance, p, on);
            if (on) pressers.put(p, player);
        } else if (b.compare(Block.REPEATER)) {
            instance.setBlock(p, b.withProperty("delay", Integer.toString(Integer.parseInt(b.getProperty("delay")) % 4 + 1)));
        } else if (!PowerNet.powered(b)) {
            releases.put(p, ticks + Clicks.buttonTicks(b));
            instance.setBlock(p, b.withProperty("powered", "true"));
            Clicks.button(instance, p, b, true);
            pressers.put(p, player);
        }
    }

    void tick() {
        drain();
        if (!awake.getAsBoolean()) return;
        ticks++;
        releaseButtons();
        pressPlates();
        boolean running = circuits.getAsBoolean();
        if (running && !wasRunning) network.wake();
        wasRunning = running;
        if (running && network.tick()) {
            for (BlockVec p : List.copyOf(mechanisms)) {
                Block b = network.block(p);
                if (Pistons.piston(b)) pistons.update(p);
                else if (b.compare(Block.PISTON_HEAD)) pistons.checkHead(p);
            }
        }
        watchTriggers(running);
    }

    private void drain() {
        for (Object next; (next = inbox.poll()) != null; ) {
            if (next instanceof Unload(int chunkX, int chunkZ)) {
                network.forgetChunk(chunkX, chunkZ);
                plates.removeIf(p -> p.chunkX() == chunkX && p.chunkZ() == chunkZ);
                mechanisms.removeIf(p -> p.chunkX() == chunkX && p.chunkZ() == chunkZ);
                continue;
            }
            BlockVec p = (BlockVec) next;
            boolean kept = network.changed(p);
            Block b = network.block(p);
            boolean tracked = kept && PowerNet.interesting(b);
            if (tracked && b.key().value().endsWith("pressure_plate")) plates.add(p); else plates.remove(p);
            if (tracked && (Pistons.piston(b) || b.compare(Block.PISTON_HEAD))) mechanisms.add(p); else mechanisms.remove(p);
            // A button saved mid-press has lost its timer.
            if (b.key().value().endsWith("_button") && PowerNet.powered(b)) releases.putIfAbsent(p, ticks + Clicks.buttonTicks(b));
            if (!kept && !reportedCap) {
                reportedCap = true;
                LOGGER.info("Redstone cap of {} components reached in instance {}; new components stay inert",
                        PowerNet.MAX_TRACKED, instance.getUuid());
            }
        }
    }

    private void releaseButtons() {
        for (var entry : List.copyOf(releases.entrySet())) {
            if (entry.getValue() > ticks) continue;
            releases.remove(entry.getKey());
            Block b = network.block(entry.getKey());
            if (b.key().value().endsWith("_button") && PowerNet.powered(b)) {
                network.set(entry.getKey(), b.withProperty("powered", "false"));
                Clicks.button(instance, entry.getKey(), b, false);
            }
        }
    }

    private void pressPlates() {
        for (BlockVec p : List.copyOf(plates)) {
            Block b = network.block(p);
            if (!b.key().value().endsWith("pressure_plate")) continue;
            int count = 0;
            Player first = null;
            boolean living = Clicks.stoneFamily(b);
            for (Entity e : instance.getNearbyEntities(p.add(.5, .1, .5), 2)) {
                if (e instanceof Player player && player.getGameMode() == GameMode.SPECTATOR) continue;
                if (living && !(e instanceof LivingEntity)) continue;
                if (!PLATE.intersectEntity(p.add(.5, 0, .5), e)) continue;
                count++;
                if (first == null && e instanceof Player player) first = player;
            }
            int strength = b.compare(Block.LIGHT_WEIGHTED_PRESSURE_PLATE) ? Math.min(15, count)
                    : b.compare(Block.HEAVY_WEIGHTED_PRESSURE_PLATE) ? Math.min(15, (count + 9) / 10) : count > 0 ? 15 : 0;
            int was = strength(b);
            if (count > 0) plateHeld.put(p, ticks);
            else if (was > 0 && ticks - plateHeld.getOrDefault(p, 0) < PLATE_RELEASE_TICKS) continue;
            else plateHeld.remove(p);
            if (was == strength) continue;
            network.set(p, b.properties().containsKey("power") ? b.withProperty("power", Integer.toString(strength))
                    : b.withProperty("powered", Boolean.toString(strength > 0)));
            if ((was > 0) != (strength > 0)) Clicks.plate(instance, p, b, strength > 0);
            if (was == 0 && first != null) pressers.put(p, first);
        }
    }

    private static int strength(Block b) {
        String power = b.getProperty("power");
        return power != null ? Integer.parseInt(power) : PowerNet.powered(b) ? 15 : 0;
    }

    /** Fires block_powered on wired blocks as they turn on: a press always counts, a signal only with circuits running. */
    private void watchTriggers(boolean running) {
        if (house == null) { pressers.clear(); return; }
        Set<BlockVec> wired = new HashSet<>(BlockTriggerRuntime.poweredTriggers(house));
        for (BlockVec p : wired) {
            Block b = network.block(p);
            boolean lamp = b.compare(Block.REDSTONE_LAMP) || b.key().value().startsWith("redstone_") && b.key().value().endsWith("torch");
            boolean on = PowerNet.powered(b) || strength(b) > 0 || lamp && "true".equals(b.getProperty("lit"))
                    || running && network.hasPower(p);
            Boolean before = lastOn.put(p, on);
            if (on && Boolean.FALSE.equals(before)) BlockTriggerRuntime.powered(pressers.remove(p), house, instance, b, p);
        }
        lastOn.keySet().retainAll(wired);
        pressers.keySet().retainAll(wired);
    }

    int tracked() { return network.size(); }
}
