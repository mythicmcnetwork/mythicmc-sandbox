package com.mythicmc.sandboxmc.block.redstone;

import com.mythicmc.sandboxmc.block.ButtonPress;
import com.mythicmc.sandboxmc.block.PressurePlate;
import net.kyori.adventure.sound.Sound;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.sound.SoundEvent;

/** Click sounds and press times. The sounds come from the visual-only ButtonPress and PressurePlate. */
final class Clicks {
    private Clicks() {}

    static boolean stoneFamily(Block block) {
        String key = block.key().value();
        return key.startsWith("stone_") || key.startsWith("polished_blackstone_");
    }

    static int buttonTicks(Block block) {
        return stoneFamily(block) ? 20 : 30;
    }

    static void button(Instance instance, Point at, Block block, boolean on) {
        play(instance, at, ButtonPress.sound(block, on), .6f);
    }

    static void plate(Instance instance, Point at, Block block, boolean on) {
        play(instance, at, PressurePlate.sound(block, on), .7f);
    }

    static void lever(Instance instance, Point at, boolean on) {
        play(instance, at, SoundEvent.BLOCK_LEVER_CLICK, on ? .6f : .5f);
    }

    private static void play(Instance instance, Point at, SoundEvent sound, float pitch) {
        instance.playSound(Sound.sound(sound, Sound.Source.BLOCK, .3f, pitch), at.blockX() + .5, at.blockY() + .5, at.blockZ() + .5);
    }
}
