package com.mythicmc.sandboxmc.block;

import net.kyori.adventure.sound.Sound;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.player.PlayerBlockInteractEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.sound.SoundEvent;
import net.minestom.server.timer.TaskSchedule;

/**
 * Right-click presses a button and pops it back. Visual only and not registered: the sandbox uses
 * block/redstone, which borrows {@link #sound}.
 */
public final class ButtonPress {

    private static final int STONE_DELAY_TICKS = 30;
    private static final int WOODEN_DELAY_TICKS = 20;

    private static boolean registered;

    private ButtonPress() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        MinecraftServer.getGlobalEventHandler().addListener(PlayerBlockInteractEvent.class, event -> {
            if (event.isCancelled() || event.getHand() != PlayerHand.MAIN) {
                return;
            }
            Block block = event.getBlock();
            if (!block.key().value().endsWith("_button")) {
                return;
            }
            if ("true".equals(block.getProperty("powered"))) {
                return;
            }
            event.setBlockingItemUse(true);

            boolean stone = isStoneFamily(block);
            SoundEvent on = stone ? SoundEvent.BLOCK_STONE_BUTTON_CLICK_ON : woodenOn(block);
            SoundEvent off = stone ? SoundEvent.BLOCK_STONE_BUTTON_CLICK_OFF : woodenOff(block);
            int delay = stone ? STONE_DELAY_TICKS : WOODEN_DELAY_TICKS;

            BlockVec pos = event.getBlockPosition();
            Instance instance = event.getInstance();
            String key = block.key().value();

            instance.setBlock(pos, block.withProperty("powered", "true"));
            play(instance, pos, on);

            instance.scheduler().buildTask(() -> {
                Block current = instance.getBlock(pos);
                if (current.key().value().equals(key) && "true".equals(current.getProperty("powered"))) {
                    instance.setBlock(pos, current.withProperty("powered", "false"));
                    play(instance, pos, off);
                }
            }).delay(TaskSchedule.tick(delay)).schedule();
        });
    }

    public static SoundEvent sound(Block block, boolean on) {
        if (isStoneFamily(block)) return on ? SoundEvent.BLOCK_STONE_BUTTON_CLICK_ON : SoundEvent.BLOCK_STONE_BUTTON_CLICK_OFF;
        return on ? woodenOn(block) : woodenOff(block);
    }

    private static boolean isStoneFamily(Block block) {
        String key = block.key().value();
        return key.equals("stone_button") || key.equals("polished_blackstone_button");
    }

    private static SoundEvent woodenOn(Block block) {
        String key = block.key().value();
        if (key.startsWith("bamboo")) return SoundEvent.BLOCK_BAMBOO_WOOD_BUTTON_CLICK_ON;
        if (key.startsWith("cherry")) return SoundEvent.BLOCK_CHERRY_WOOD_BUTTON_CLICK_ON;
        if (key.startsWith("crimson") || key.startsWith("warped")) return SoundEvent.BLOCK_NETHER_WOOD_BUTTON_CLICK_ON;
        return SoundEvent.BLOCK_WOODEN_BUTTON_CLICK_ON;
    }

    private static SoundEvent woodenOff(Block block) {
        String key = block.key().value();
        if (key.startsWith("bamboo")) return SoundEvent.BLOCK_BAMBOO_WOOD_BUTTON_CLICK_OFF;
        if (key.startsWith("cherry")) return SoundEvent.BLOCK_CHERRY_WOOD_BUTTON_CLICK_OFF;
        if (key.startsWith("crimson") || key.startsWith("warped")) return SoundEvent.BLOCK_NETHER_WOOD_BUTTON_CLICK_OFF;
        return SoundEvent.BLOCK_WOODEN_BUTTON_CLICK_OFF;
    }

    private static void play(Instance instance, BlockVec pos, SoundEvent sound) {
        instance.playSound(Sound.sound(sound, Sound.Source.BLOCK, 0.3f, 0.6f),
                pos.blockX() + 0.5, pos.blockY() + 0.5, pos.blockZ() + 0.5);
    }
}
