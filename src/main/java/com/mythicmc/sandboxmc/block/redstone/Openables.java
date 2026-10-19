/*
 * Doors and trapdoors ported from BasicRedstone (https://github.com/TogAr2/BasicRedstone, commit 2d422de0),
 * MIT License, Copyright (c) 2021 Bloepiloepi. Full notice: META-INF/LICENSE-basicredstone.txt.
 * Fence gates come from Arcade. Opening by hand stays with blocks-and-stuff's click rules.
 */
package com.mythicmc.sandboxmc.block.redstone;

import net.kyori.adventure.sound.Sound;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockFace;
import net.minestom.server.sound.SoundEvent;

/** Doors, trapdoors and fence gates open while powered. */
final class Openables {
    private Openables() {}

    static boolean is(Block block) {
        String name = block.key().value();
        return name.endsWith("_door") || name.endsWith("_trapdoor") || name.endsWith("_fence_gate");
    }

    static void power(PowerNet net, Point at, Block block, boolean power) {
        if (!block.key().value().endsWith("_door")) {
            if (PowerNet.powered(block) != power) open(net, at, power, true);
            return;
        }
        Point other = at.relative("lower".equals(block.getProperty("half")) ? BlockFace.TOP : BlockFace.BOTTOM);
        boolean hasOther = net.block(other).key().value().endsWith("_door");
        if (power) {
            if (PowerNet.powered(block)) return;
        } else if (hasOther && net.hasPower(other)) {
            return; // the other half still holds the door open
        }
        open(net, at, power, true);
        if (hasOther) open(net, other, power, false);
    }

    private static void open(PowerNet net, Point at, boolean open, boolean sound) {
        Block block = net.block(at);
        boolean changed = !String.valueOf(open).equals(block.getProperty("open"));
        net.set(at, block.withProperty("open", Boolean.toString(open)).withProperty("powered", Boolean.toString(open)));
        if (changed && sound) net.instance().playSound(Sound.sound(sound(block, open), Sound.Source.BLOCK, 1f, 1f),
                at.blockX() + .5, at.blockY() + .5, at.blockZ() + .5);
    }

    private static SoundEvent sound(Block block, boolean open) {
        String name = block.key().value();
        boolean iron = name.startsWith("iron_");
        boolean copper = name.contains("copper_");
        if (name.endsWith("_fence_gate")) return open ? SoundEvent.BLOCK_FENCE_GATE_OPEN : SoundEvent.BLOCK_FENCE_GATE_CLOSE;
        if (name.endsWith("_trapdoor")) {
            if (iron) return open ? SoundEvent.BLOCK_IRON_TRAPDOOR_OPEN : SoundEvent.BLOCK_IRON_TRAPDOOR_CLOSE;
            if (copper) return open ? SoundEvent.BLOCK_COPPER_TRAPDOOR_OPEN : SoundEvent.BLOCK_COPPER_TRAPDOOR_CLOSE;
            return open ? SoundEvent.BLOCK_WOODEN_TRAPDOOR_OPEN : SoundEvent.BLOCK_WOODEN_TRAPDOOR_CLOSE;
        }
        if (iron) return open ? SoundEvent.BLOCK_IRON_DOOR_OPEN : SoundEvent.BLOCK_IRON_DOOR_CLOSE;
        if (copper) return open ? SoundEvent.BLOCK_COPPER_DOOR_OPEN : SoundEvent.BLOCK_COPPER_DOOR_CLOSE;
        return open ? SoundEvent.BLOCK_WOODEN_DOOR_OPEN : SoundEvent.BLOCK_WOODEN_DOOR_CLOSE;
    }
}
