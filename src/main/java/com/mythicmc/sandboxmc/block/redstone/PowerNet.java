/*
 * Ported from BasicRedstone (https://github.com/TogAr2/BasicRedstone, commit 2d422de0), MIT License,
 * Copyright (c) 2021 Bloepiloepi. Full notice: META-INF/LICENSE-basicredstone.txt.
 * Taken from Arcade's 26.2 rewrite (state-derived signals, dust attenuation, repeaters, torches,
 * observers, lamps); the sandbox adds the plot cap, the dirty gate and drops TNT.
 */
package com.mythicmc.sandboxmc.block.redstone;

import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockFace;

import java.util.*;
import java.util.function.Predicate;

/** One plot's circuit state. Only the plot's tick thread touches it; PlotRedstone queues everything else. */
final class PowerNet {
    static final int MAX_TRACKED = 2048;
    private static final BlockFace[] HORIZONTAL = {BlockFace.NORTH, BlockFace.SOUTH, BlockFace.WEST, BlockFace.EAST};
    private static BitSet interestingStates;
    private final Instance instance;
    private final Predicate<Point> inside;
    private final Set<BlockVec> tracked = new HashSet<>();
    private final Map<BlockVec, Integer> wirePower = new HashMap<>();
    private final Map<BlockVec, Pending> pending = new HashMap<>();
    private final Map<BlockVec, Block> observed = new HashMap<>();
    private final Map<BlockVec, Boolean> consumerPower = new HashMap<>();
    private int ticks;
    private boolean dirty = true;
    private boolean capped;
    private record Pending(int due, boolean powered, int id) {}

    PowerNet(Instance instance, Predicate<Point> inside) {
        this.instance = instance;
        this.inside = inside;
    }

    /** False when the plot cap refused a new component. */
    boolean changed(BlockVec p) {
        dirty = true;
        if (inside.test(p) && interesting(block(p))) {
            if (tracked.contains(p)) return true;
            if (tracked.size() >= MAX_TRACKED) { capped = true; return false; }
            tracked.add(p);
            return true;
        }
        forget(p);
        return true;
    }
    void forget(BlockVec p) {
        tracked.remove(p); pending.remove(p); observed.remove(p); consumerPower.remove(p); wirePower.remove(p);
    }
    void forgetChunk(int chunkX, int chunkZ) {
        for (BlockVec p : List.copyOf(tracked))
            if (p.chunkX() == chunkX && p.chunkZ() == chunkZ) forget(p);
    }
    void wake() { dirty = true; }
    boolean capped() { return capped; }
    int size() { return tracked.size(); }

    static boolean interesting(Block b) {
        String name = b.key().value();
        return wire(b) || b.signalSource() || b.compare(Block.REDSTONE_LAMP)
                || Pistons.piston(b) || b.compare(Block.PISTON_HEAD) || Openables.is(b)
                || name.endsWith("pressure_plate");
    }
    /** Every block state the network cares about, for the chunk-load scan. */
    static synchronized BitSet interestingStates() {
        if (interestingStates == null) {
            BitSet states = new BitSet(Block.statesCount());
            for (Block block : Block.values())
                if (interesting(block)) for (Block state : block.possibleStates()) states.set(state.stateId());
            interestingStates = states;
        }
        return interestingStates;
    }

    Block block(Point p) {
        var d = instance.getCachedDimensionType();
        return p.y() < d.minY() || p.y() >= d.maxY() || !instance.isChunkLoaded(p) ? Block.AIR : instance.getBlock(p);
    }
    boolean hasPowerFrom(Point position, BlockFace face) { return signalFrom(position.relative(face), position, true) > 0; }
    boolean hasPower(Point position) { return input(position, true) > 0; }
    int input(Point position, boolean dust) {
        int power = 0;
        for (BlockFace face : BlockFace.values()) power = Math.max(power, signalFrom(position.relative(face), position, dust));
        return power;
    }
    private int signalFrom(Point source, Point target, boolean dust) {
        Block b = block(source);
        int value = emitted(source, b, target, false, dust);
        if (b.redstoneConductor()) {
            for (BlockFace face : BlockFace.values()) {
                Point adjacent = source.relative(face);
                value = Math.max(value, emitted(adjacent, block(adjacent), source, true, dust));
            }
        }
        return value;
    }
    private int emitted(Point p, Block b, Point target, boolean strong, boolean dust) {
        String name = b.key().value();
        if (wire(b)) {
            if (!dust) return 0;
            if (target.blockY() < p.blockY()) return wirePower.getOrDefault(p.asBlockVec(), 0);
            if (strong || target.blockY() != p.blockY()) return 0;
            BlockFace direction = direction(p, target);
            return direction != null && connected(b, direction) ? wirePower.getOrDefault(p.asBlockVec(), 0) : 0;
        }
        if (b.compare(Block.REDSTONE_BLOCK)) return strong ? 0 : 15;
        if (b.compare(Block.LEVER) || name.endsWith("_button")) {
            if (!powered(b)) return 0;
            return !strong || p.relative(attachedFace(b).getOppositeFace()).sameBlock(target) ? 15 : 0;
        }
        if (name.endsWith("pressure_plate")) {
            int power = b.properties().containsKey("power") ? Integer.parseInt(b.getProperty("power")) : powered(b) ? 15 : 0;
            return !strong || target.blockY() < p.blockY() ? power : 0;
        }
        if (torch(b)) {
            if (!"true".equals(b.getProperty("lit"))) return 0;
            Point support = b.compare(Block.REDSTONE_WALL_TORCH) ? p.relative(facing(b).getOppositeFace()) : p.sub(0, 1, 0);
            if (support.sameBlock(target)) return 0;
            return !strong || target.blockY() > p.blockY() ? 15 : 0;
        }
        if (b.compare(Block.REPEATER) || b.compare(Block.OBSERVER)) {
            return powered(b) && p.relative(facing(b).getOppositeFace()).sameBlock(target) ? 15 : 0;
        }
        return 0;
    }
    private static BlockFace direction(Point from, Point to) {
        for (BlockFace f : BlockFace.values()) if (from.relative(f).sameBlock(to)) return f;
        return null;
    }
    private static boolean connected(Block b, BlockFace face) {
        String value = b.getProperty(face.name().toLowerCase(Locale.ROOT));
        return value != null && !value.equals("none");
    }
    static boolean wire(Block b) { return b.compare(Block.REDSTONE_WIRE); }
    private static boolean torch(Block b) { return b.compare(Block.REDSTONE_TORCH) || b.compare(Block.REDSTONE_WALL_TORCH); }
    static boolean powered(Block b) { return "true".equals(b.getProperty("powered")); }

    static BlockFace facing(Block block) {
        String name = block.getProperty("facing");
        for (BlockFace face : BlockFace.values()) if (face.toDirection().name().equalsIgnoreCase(name)) return face;
        return null;
    }
    /** The face a lever or button hangs from. */
    static BlockFace attachedFace(Block block) {
        return switch (String.valueOf(block.getProperty("face"))) {
            case "floor" -> BlockFace.TOP;
            case "ceiling" -> BlockFace.BOTTOM;
            default -> facing(block);
        };
    }

    private List<BlockVec> wireNeighbors(BlockVec p) {
        List<BlockVec> result = new ArrayList<>();
        for (BlockFace face : HORIZONTAL) {
            var side = p.relative(face).asBlockVec();
            if (wire(block(side))) result.add(side);
            else if (block(side).redstoneConductor() && !block(p.add(0, 1, 0)).redstoneConductor()
                    && wire(block(side.add(0, 1, 0)))) result.add(side.add(0, 1, 0));
            else if (!block(side).redstoneConductor() && wire(block(side.sub(0, 1, 0)))) result.add(side.sub(0, 1, 0));
        }
        return result;
    }
    private void connections(BlockVec p) {
        Block b = block(p);
        Map<String, String> values = new HashMap<>();
        for (BlockFace face : HORIZONTAL) {
            Point side = p.relative(face);
            Block next = block(side);
            boolean diode = next.compare(Block.REPEATER) || next.compare(Block.OBSERVER);
            boolean connect = wire(next) || (next.signalSource() && !diode)
                    || (diode && (facing(next) == face || facing(next) == face.getOppositeFace()));
            String value = connect ? "side" : "none";
            if (!connect && next.redstoneConductor() && !block(p.add(0, 1, 0)).redstoneConductor()
                    && wire(block(side.add(0, 1, 0)))) value = "up";
            else if (!connect && !next.redstoneConductor() && wire(block(side.sub(0, 1, 0)))) value = "side";
            values.put(face.name().toLowerCase(Locale.ROOT), value);
        }
        boolean ns = !values.get("north").equals("none") || !values.get("south").equals("none");
        boolean ew = !values.get("east").equals("none") || !values.get("west").equals("none");
        if (!ns) { values.put("east", "side"); values.put("west", "side"); }
        if (!ew) { values.put("north", "side"); values.put("south", "side"); }
        set(p, b.withProperties(values));
    }
    private void settleDust() {
        wirePower.clear();
        var wires = tracked.stream().filter(p -> wire(block(p))).toList();
        for (var p : wires) connections(p);
        ArrayDeque<BlockVec> queue = new ArrayDeque<>();
        for (var p : wires) {
            int power = input(p, false);
            if (power > 0) { wirePower.put(p, power); queue.add(p); }
        }
        while (!queue.isEmpty()) {
            var p = queue.remove();
            int power = wirePower.get(p) - 1;
            if (power <= 0) continue;
            for (var next : wireNeighbors(p)) if (power > wirePower.getOrDefault(next, 0)) {
                wirePower.put(next, power); queue.add(next);
            }
        }
        for (var p : wires) set(p, block(p).withProperty("power", Integer.toString(wirePower.getOrDefault(p, 0))));
    }

    /**
     * Settles one tick. Skipped while nothing changed and no delay is due, so an idle circuit costs nothing;
     * every block write in the plot wakes it, which also covers what observers watch. Returns whether it ran.
     */
    boolean tick() {
        ticks++;
        if (!dirty && pending.isEmpty()) return false;
        dirty = false;
        for (var entry : List.copyOf(pending.entrySet())) {
            if (entry.getValue().due > ticks) continue;
            pending.remove(entry.getKey());
            var p = entry.getKey(); var change = entry.getValue(); var b = block(p);
            if (b.id() != change.id) continue;
            if (b.compare(Block.REPEATER) && locked(p, b)) continue;
            String property = torch(b) || b.compare(Block.REDSTONE_LAMP) ? "lit" : "powered";
            set(p, b.withProperty(property, Boolean.toString(change.powered)));
            if (b.compare(Block.OBSERVER) && change.powered) delay(p, false, 2);
        }
        settleDust();
        for (var p : List.copyOf(tracked)) {
            Block b = block(p);
            if (b.compare(Block.REPEATER)) {
                boolean lock = locked(p, b);
                set(p, b.withProperty("locked", Boolean.toString(lock)));
                if (!lock) {
                    boolean power = signalFrom(p.relative(facing(b)), p, true) > 0;
                    if (power != powered(b)) delay(p, power, 2 * Integer.parseInt(b.getProperty("delay")));
                }
            } else if (torch(b)) {
                Point support = b.compare(Block.REDSTONE_WALL_TORCH) ? p.relative(facing(b).getOppositeFace()) : p.sub(0, 1, 0);
                boolean lit = !hasPower(support);
                if (lit != "true".equals(b.getProperty("lit"))) delay(p, lit, 2);
            } else if (b.compare(Block.OBSERVER)) {
                Block state = block(p.relative(facing(b)));
                Block previous = observed.put(p, state);
                if (previous != null && !previous.equals(state) && !powered(b)) delay(p, true, 2);
            } else if (b.compare(Block.REDSTONE_LAMP)) {
                if (hasPower(p)) { pending.remove(p); set(p, b.withProperty("lit", "true")); }
                else if ("true".equals(b.getProperty("lit"))) delay(p, false, 4);
            } else if (Openables.is(b)) {
                boolean power = hasPower(p);
                boolean previous = consumerPower.getOrDefault(p, powered(b));
                consumerPower.put(p, power);
                if (previous != power) Openables.power(this, p, b, power);
            }
        }
        return true;
    }
    private boolean locked(BlockVec p, Block b) {
        BlockFace facing = facing(b);
        for (BlockFace side : HORIZONTAL) {
            if (side == facing || side == facing.getOppositeFace()) continue;
            Point at = p.relative(side); Block other = block(at);
            if (other.compare(Block.REPEATER) && emitted(at, other, p, false, true) > 0) return true;
        }
        return false;
    }
    private void delay(BlockVec p, boolean power, int delay) {
        pending.putIfAbsent(p, new Pending(ticks + delay, power, block(p).id()));
    }
    void set(Point p, Block b) {
        if (inside.test(p) && instance.isChunkLoaded(p) && !block(p).equals(b)) instance.setBlock(p, b);
    }
    Instance instance() { return instance; }
}
