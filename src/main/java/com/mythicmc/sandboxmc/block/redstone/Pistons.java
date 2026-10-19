package com.mythicmc.sandboxmc.block.redstone;

import net.kyori.adventure.sound.Sound;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockFace;
import net.minestom.server.sound.SoundEvent;

import java.util.*;
import java.util.function.Predicate;

/**
 * Pistons push up to twelve blocks and drag slime and honey assemblies; sticky pistons pull one back.
 * Ported from Arcade. Blocks in the way that would pop off just break, since the sandbox never drops items,
 * and nothing moves past the plot edge. Block entities never move, so container stores stay keyed right.
 */
final class Pistons {
    private static final BoundingBox CELL = new BoundingBox(1, 1, 1);
    private final PowerNet network;
    private final Predicate<Point> inside;

    Pistons(PowerNet network, Predicate<Point> inside) {
        this.network = network; this.inside = inside;
    }
    static boolean piston(Block block) { return block.compare(Block.PISTON) || block.compare(Block.STICKY_PISTON); }

    void update(Point point) {
        BlockVec base = point.asBlockVec(); Block b = network.block(base);
        if (!piston(b)) return;
        BlockFace face = PowerNet.facing(b);
        // Java pistons ignore their front face and also respond to power around the block above.
        boolean power = false;
        for (BlockFace f : BlockFace.values()) if (f != face && network.hasPowerFrom(base, f)) power = true;
        if (network.hasPower(base.add(0, 1, 0))) power = true;
        boolean extended = "true".equals(b.getProperty("extended"));
        if (extended == power) return;
        BlockVec front = base.relative(face).asBlockVec();
        if (!inside.test(front)) return;
        if (power) {
            var plan = new Plan(base, face, true);
            if (!plan.collect(front, true)) return;
            plan.move();
            network.set(base, b.withProperty("extended", "true"));
            network.set(front, Block.PISTON_HEAD.withProperty("facing", b.getProperty("facing"))
                    .withProperty("type", b.compare(Block.STICKY_PISTON) ? "sticky" : "normal"));
            pushEntities(front, face);
        } else {
            network.set(base, b.withProperty("extended", "false"));
            Block head = network.block(front);
            if (head.compare(Block.PISTON_HEAD) && Objects.equals(head.getProperty("facing"), b.getProperty("facing")))
                network.set(front, Block.AIR);
            if (b.compare(Block.STICKY_PISTON)) {
                var plan = new Plan(base, face.getOppositeFace(), false);
                BlockVec pull = front.relative(face).asBlockVec();
                if (movable(network.block(pull)) && plan.collect(pull, false)) plan.move();
            }
        }
        network.instance().playSound(Sound.sound(power ? SoundEvent.BLOCK_PISTON_EXTEND : SoundEvent.BLOCK_PISTON_CONTRACT,
                Sound.Source.BLOCK, .5f, .7f), base.add(.5, .5, .5));
    }
    void checkHead(Point p) {
        Block head = network.block(p);
        if (!head.compare(Block.PISTON_HEAD)) return;
        Point base = p.relative(PowerNet.facing(head).getOppositeFace());
        Block b = network.block(base);
        if (!piston(b) || !"true".equals(b.getProperty("extended"))
                || !Objects.equals(head.getProperty("facing"), b.getProperty("facing"))) network.set(p, Block.AIR);
    }
    private static boolean sticky(Block b) { return b.compare(Block.SLIME_BLOCK) || b.compare(Block.HONEY_BLOCK); }
    private static boolean sticks(Block a, Block b) {
        return !(a.compare(Block.SLIME_BLOCK) && b.compare(Block.HONEY_BLOCK))
                && !(a.compare(Block.HONEY_BLOCK) && b.compare(Block.SLIME_BLOCK))
                && !b.key().value().endsWith("_glazed_terracotta");
    }
    static boolean movable(Block b) {
        return !b.isAir() && !b.liquid() && b.hardness() >= 0 && b.blockEntityType() == null
                && !b.compare(Block.OBSIDIAN) && !b.compare(Block.CRYING_OBSIDIAN)
                && !b.compare(Block.RESPAWN_ANCHOR) && !b.compare(Block.REINFORCED_DEEPSLATE)
                && !b.compare(Block.PISTON_HEAD) && !b.compare(Block.MOVING_PISTON)
                && !(piston(b) && "true".equals(b.getProperty("extended")));
    }
    private static boolean fragile(Block b) {
        String n = b.key().value();
        return b.blockEntityType() == null && (b.replaceable() || b.compare(Block.REDSTONE_WIRE) || n.endsWith("torch")
                || n.endsWith("_button") || n.endsWith("pressure_plate") || b.compare(Block.REPEATER)
                || b.compare(Block.COMPARATOR) || n.endsWith("_rail") || b.compare(Block.RAIL)
                || n.endsWith("_flower") || n.endsWith("_sapling") || n.endsWith("_carpet"));
    }
    private final class Plan {
        final BlockVec base; final BlockFace direction; final boolean pushing;
        final Map<BlockVec, Block> moves = new LinkedHashMap<>();
        final Set<BlockVec> breaks = new LinkedHashSet<>();
        Plan(BlockVec base, BlockFace direction, boolean pushing) { this.base = base; this.direction = direction; this.pushing = pushing; }
        boolean collect(BlockVec p, boolean destroy) {
            if (!inside.test(p) || !network.instance().isChunkLoaded(p) || p.equals(base)) return false;
            Block b = network.block(p);
            if (b.isAir() || b.liquid()) return true;
            if (moves.containsKey(p)) return true;
            if (fragile(b)) {
                if (!destroy) return false;
                breaks.add(p); return true;
            }
            if (!movable(b) || moves.size() >= 12) return false;
            moves.put(p, b);
            if (!collect(p.relative(direction).asBlockVec(), pushing)) return false;
            if (sticky(b)) for (BlockFace side : BlockFace.values()) {
                if (side == direction) continue;
                BlockVec attached = p.relative(side).asBlockVec();
                if (attached.equals(base)) continue;
                Block other = network.block(attached);
                if (!other.isAir() && !other.liquid() && !fragile(other) && sticks(b, other)
                        && !collect(attached, false)) return false;
            }
            return true;
        }
        void move() {
            for (var p : breaks) network.set(p, Block.AIR);
            for (var p : moves.keySet()) network.set(p, Block.AIR);
            var ordered = new ArrayList<>(moves.entrySet());
            var normal = direction.toDirection();
            ordered.sort(Comparator.comparingDouble((Map.Entry<BlockVec, Block> e) ->
                    e.getKey().x() * normal.normalX() + e.getKey().y() * normal.normalY() + e.getKey().z() * normal.normalZ()).reversed());
            for (var entry : ordered) {
                Point destination = entry.getKey().relative(direction);
                pushEntities(destination, direction);
                network.set(destination, entry.getValue());
            }
        }
    }
    private void pushEntities(Point destination, BlockFace direction) {
        var d = direction.toDirection();
        Point center = destination.add(.5, 0, .5);
        for (var entity : Set.copyOf(network.instance().getEntities())) {
            if (entity instanceof Player p && p.getGameMode() == GameMode.SPECTATOR) continue;
            if (CELL.intersectEntity(center, entity)) {
                var to = entity.getPosition().add(d.normalX(), d.normalY(), d.normalZ());
                if (inside.test(to)) entity.teleport(to);
                entity.setVelocity(new Vec(d.normalX(), d.normalY(), d.normalZ()).mul(4));
            }
        }
    }
}
