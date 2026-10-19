package com.mythicmc.sandboxmc.block;

import net.kyori.adventure.sound.Sound;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Entity;
import net.minestom.server.event.player.PlayerMoveEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.sound.SoundEvent;
import net.minestom.server.timer.TaskSchedule;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stepping on a pressure plate presses it; a per-tick task releases it once clear for {@link #RELEASE_DELAY_TICKS}.
 * Visual only and not registered: the sandbox uses block/redstone, which borrows {@link #sound}.
 */
public final class PressurePlate {

    private static final int RELEASE_DELAY_TICKS = 10;

    // Pressed plate -> ticks clear until release; refreshed while the cell is occupied.
    private static final Map<PlateKey, int[]> PRESSED = new ConcurrentHashMap<>();

    private static boolean registered;

    private PressurePlate() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        MinecraftServer.getGlobalEventHandler().addListener(PlayerMoveEvent.class, event -> {
            Instance instance = event.getInstance();
            Pos p = event.getNewPosition();
            int x = p.blockX();
            int y = p.blockY();
            int z = p.blockZ();
            Block block = instance.getBlock(x, y, z);
            if (!isPlate(block)) {
                return;
            }
            PlateKey key = new PlateKey(instance, x, y, z);
            int[] existing = PRESSED.get(key);
            if (existing != null) {
                existing[0] = RELEASE_DELAY_TICKS;
                return;
            }
            instance.setBlock(x, y, z, pressed(block));
            play(instance, x, y, z, onSound(block));
            PRESSED.put(key, new int[]{RELEASE_DELAY_TICKS});
        });

        MinecraftServer.getSchedulerManager().buildTask(PressurePlate::tick)
                .repeat(TaskSchedule.tick(1)).schedule();
    }

    private static void tick() {
        for (Map.Entry<PlateKey, int[]> entry : PRESSED.entrySet()) {
            PlateKey key = entry.getKey();
            Block current = key.instance.getBlock(key.x, key.y, key.z);
            if (!isPlate(current)) {
                PRESSED.remove(key);
                continue;
            }
            if (occupied(key)) {
                entry.getValue()[0] = RELEASE_DELAY_TICKS;
                continue;
            }
            if (--entry.getValue()[0] <= 0) {
                key.instance.setBlock(key.x, key.y, key.z, released(current));
                play(key.instance, key.x, key.y, key.z, offSound(current));
                PRESSED.remove(key);
            }
        }
    }

    private static boolean occupied(PlateKey key) {
        Vec centre = new Vec(key.x + 0.5, key.y + 0.5, key.z + 0.5);
        for (Entity entity : key.instance.getNearbyEntities(centre, 1.5)) {
            Pos pos = entity.getPosition();
            if (pos.blockX() == key.x && pos.blockY() == key.y && pos.blockZ() == key.z) {
                return true;
            }
        }
        return false;
    }

    private static boolean isPlate(Block block) {
        return block.key().value().endsWith("_pressure_plate");
    }

    // Weighted plates use a 0-15 "power" level; the others a boolean "powered".
    private static Block pressed(Block block) {
        return block.getProperty("power") != null
                ? block.withProperty("power", "15")
                : block.withProperty("powered", "true");
    }

    private static Block released(Block block) {
        return block.getProperty("power") != null
                ? block.withProperty("power", "0")
                : block.withProperty("powered", "false");
    }

    public static SoundEvent sound(Block block, boolean on) {
        return on ? onSound(block) : offSound(block);
    }

    private static SoundEvent onSound(Block block) {
        String key = block.key().value();
        if (key.equals("stone_pressure_plate") || key.equals("polished_blackstone_pressure_plate"))
            return SoundEvent.BLOCK_STONE_PRESSURE_PLATE_CLICK_ON;
        if (key.endsWith("weighted_pressure_plate")) return SoundEvent.BLOCK_METAL_PRESSURE_PLATE_CLICK_ON;
        if (key.startsWith("bamboo")) return SoundEvent.BLOCK_BAMBOO_WOOD_PRESSURE_PLATE_CLICK_ON;
        if (key.startsWith("cherry")) return SoundEvent.BLOCK_CHERRY_WOOD_PRESSURE_PLATE_CLICK_ON;
        if (key.startsWith("crimson") || key.startsWith("warped")) return SoundEvent.BLOCK_NETHER_WOOD_PRESSURE_PLATE_CLICK_ON;
        return SoundEvent.BLOCK_WOODEN_PRESSURE_PLATE_CLICK_ON;
    }

    private static SoundEvent offSound(Block block) {
        String key = block.key().value();
        if (key.equals("stone_pressure_plate") || key.equals("polished_blackstone_pressure_plate"))
            return SoundEvent.BLOCK_STONE_PRESSURE_PLATE_CLICK_OFF;
        if (key.endsWith("weighted_pressure_plate")) return SoundEvent.BLOCK_METAL_PRESSURE_PLATE_CLICK_OFF;
        if (key.startsWith("bamboo")) return SoundEvent.BLOCK_BAMBOO_WOOD_PRESSURE_PLATE_CLICK_OFF;
        if (key.startsWith("cherry")) return SoundEvent.BLOCK_CHERRY_WOOD_PRESSURE_PLATE_CLICK_OFF;
        if (key.startsWith("crimson") || key.startsWith("warped")) return SoundEvent.BLOCK_NETHER_WOOD_PRESSURE_PLATE_CLICK_OFF;
        return SoundEvent.BLOCK_WOODEN_PRESSURE_PLATE_CLICK_OFF;
    }

    private static void play(Instance instance, int x, int y, int z, SoundEvent sound) {
        instance.playSound(Sound.sound(sound, Sound.Source.BLOCK, 0.3f, 0.7f), x + 0.5, y + 0.5, z + 0.5);
    }

    private record PlateKey(Instance instance, int x, int y, int z) {
    }
}
