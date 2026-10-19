package com.mythicmc.sandboxmc.decoration;

import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import net.kyori.adventure.sound.Sound;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.entity.EntityAttackEvent;
import net.minestom.server.event.player.PlayerBlockBreakEvent;
import net.minestom.server.event.player.PlayerEntityInteractEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.ItemStack;
import net.minestom.server.sound.SoundEvent;
import net.minestom.server.timer.TaskSchedule;
import net.minestom.server.utils.Direction;

import java.util.ArrayList;
import java.util.List;

/** Fill, turn, empty and knock down hung paintings and item frames. Breaking never drops items here. */
public final class HangingInteraction {

    private static final int SUPPORT_SWEEP_TICKS = 100;

    private static boolean registered;

    private HangingInteraction() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        registerFrameUse();
        registerBreak();
        registerSupport();
    }

    private static void registerFrameUse() {
        MinecraftServer.getGlobalEventHandler().addListener(PlayerEntityInteractEvent.class, event -> {
            if (event.getHand() != PlayerHand.MAIN) {
                return;
            }
            if (!(event.getTarget() instanceof ItemFrame frame)) {
                return;
            }
            Player player = event.getPlayer();
            if (!Access.can(player, Capability.DECOR)) {
                return;
            }
            Instance instance = frame.getInstance();
            if (instance == null) {
                return;
            }
            if (!frame.item().isAir()) {
                frame.rotate();
                play(instance, frame, frame.glowing()
                        ? SoundEvent.ENTITY_GLOW_ITEM_FRAME_ROTATE_ITEM
                        : SoundEvent.ENTITY_ITEM_FRAME_ROTATE_ITEM);
                return;
            }
            ItemStack held = player.getItemInMainHand();
            if (held.isAir()) {
                return;
            }
            frame.item(held.withAmount(1));
            play(instance, frame, frame.glowing()
                    ? SoundEvent.ENTITY_GLOW_ITEM_FRAME_ADD_ITEM
                    : SoundEvent.ENTITY_ITEM_FRAME_ADD_ITEM);
            if (player.getGameMode() != GameMode.CREATIVE) {
                player.setItemInMainHand(held.amount() <= 1 ? ItemStack.AIR : held.withAmount(held.amount() - 1));
            }
        });
    }

    private static void registerBreak() {
        MinecraftServer.getGlobalEventHandler().addListener(EntityAttackEvent.class, event -> {
            if (!(event.getEntity() instanceof Player player)) {
                return;
            }
            Entity target = event.getTarget();
            if (!Hangings.isHanging(target)) {
                return;
            }
            if (!Access.can(player, Capability.DECOR)) {
                return;
            }
            Instance instance = target.getInstance();
            if (instance == null) {
                return;
            }
            if (target instanceof ItemFrame frame && !frame.item().isAir()) {
                frame.item(ItemStack.AIR);
                frame.rotation(net.minestom.server.utils.Rotation.NONE);
                play(instance, frame, frame.glowing()
                        ? SoundEvent.ENTITY_GLOW_ITEM_FRAME_REMOVE_ITEM
                        : SoundEvent.ENTITY_ITEM_FRAME_REMOVE_ITEM);
                return;
            }
            play(instance, target, breakSound(target));
            target.remove();
        });
    }

    /**
     * The break event misses Build Mode fills, undo and paste, so a sweep on vanilla's 100-tick interval is the
     * backstop.
     */
    private static void registerSupport() {
        MinecraftServer.getGlobalEventHandler().addListener(PlayerBlockBreakEvent.class, event -> {
            if (event.isCancelled()) {
                return;
            }
            Instance instance = event.getInstance();
            BlockVec broken = event.getBlockPosition();
            for (Entity entity : dependentsOf(instance, broken)) {
                play(instance, entity, breakSound(entity));
                entity.remove();
            }
        });
        MinecraftServer.getSchedulerManager().buildTask(HangingInteraction::sweep)
                .repeat(TaskSchedule.tick(SUPPORT_SWEEP_TICKS))
                .schedule();
    }

    private static void sweep() {
        for (Instance instance : MinecraftServer.getInstanceManager().getInstances()) {
            List<Entity> falling = new ArrayList<>();
            for (Entity entity : instance.getEntities()) {
                if (Hangings.isHanging(entity) && !supported(instance, entity)) {
                    falling.add(entity);
                }
            }
            for (Entity entity : falling) {
                play(instance, entity, breakSound(entity));
                entity.remove();
            }
        }
    }

    private static boolean supported(Instance instance, Entity entity) {
        Direction facing = facingOf(entity);
        for (BlockVec cell : cellsOf(entity)) {
            BlockVec wall = new BlockVec(cell.blockX() - facing.normalX(),
                    cell.blockY() - facing.normalY(), cell.blockZ() - facing.normalZ());
            // Unloaded chunks read as air; skip them rather than take the art down.
            if (!instance.isChunkLoaded(wall)) {
                return true;
            }
            if (!instance.getBlock(wall).solid()) {
                return false;
            }
        }
        return true;
    }

    /** Collected first: removing while iterating getEntities() mutates it. */
    private static List<Entity> dependentsOf(Instance instance, BlockVec broken) {
        List<Entity> falling = new ArrayList<>();
        for (Entity entity : instance.getEntities()) {
            if (!Hangings.isHanging(entity)) {
                continue;
            }
            Direction facing = facingOf(entity);
            List<BlockVec> cells = cellsOf(entity);
            for (BlockVec cell : cells) {
                if (cell.blockX() - facing.normalX() == broken.blockX()
                        && cell.blockY() - facing.normalY() == broken.blockY()
                        && cell.blockZ() - facing.normalZ() == broken.blockZ()) {
                    falling.add(entity);
                    break;
                }
            }
        }
        return falling;
    }

    private static Direction facingOf(Entity entity) {
        return entity instanceof Painting painting ? painting.facing() : ((ItemFrame) entity).facing();
    }

    private static List<BlockVec> cellsOf(Entity entity) {
        return entity instanceof Painting painting
                ? painting.cells() : List.of(((ItemFrame) entity).anchor());
    }

    private static SoundEvent breakSound(Entity entity) {
        if (entity instanceof ItemFrame frame) {
            return frame.glowing() ? SoundEvent.ENTITY_GLOW_ITEM_FRAME_BREAK : SoundEvent.ENTITY_ITEM_FRAME_BREAK;
        }
        return SoundEvent.ENTITY_PAINTING_BREAK;
    }

    private static void play(Instance instance, Entity at, SoundEvent sound) {
        Pos pos = at.getPosition();
        instance.playSound(Sound.sound(sound, Sound.Source.BLOCK, 1f, 1f), pos.x(), pos.y(), pos.z());
    }
}
