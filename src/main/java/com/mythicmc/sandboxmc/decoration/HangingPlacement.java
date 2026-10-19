package com.mythicmc.sandboxmc.decoration;

import com.mythicmc.sandboxmc.perf.EntityLimits;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.sound.Sound;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.entity.metadata.other.PaintingVariant;
import net.minestom.server.event.player.PlayerBlockInteractEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.registry.RegistryKey;
import net.minestom.server.sound.SoundEvent;
import net.minestom.server.tag.Tag;
import net.minestom.server.utils.Direction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Registered after the vanilla block rules, and stands down if the click was cancelled or marked blockingItemUse (a
 * chest's own use beats the held frame; sneaking hangs it instead). VisitGuard does not cover entity spawns, so
 * Capability#DECOR is checked here.
 */
public final class HangingPlacement {

    private static final Logger LOGGER = LoggerFactory.getLogger(HangingPlacement.class);

    private static final long REFUSAL_COOLDOWN_MS = 2_000;

    private static final Tag<Long> LAST_REFUSAL = Tag.Long("sandbox_hanging_refused_at");

    private static boolean registered;

    private HangingPlacement() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        MinecraftServer.getGlobalEventHandler().addListener(PlayerBlockInteractEvent.class, event -> {
            if (event.getHand() != PlayerHand.MAIN) {
                return;
            }
            if (event.isCancelled() || event.isBlockingItemUse()) {
                return;
            }
            Player player = event.getPlayer();
            ItemStack held = player.getItemInMainHand();
            Material material = held.material();
            boolean painting = material == Material.PAINTING;
            boolean frame = material == Material.ITEM_FRAME || material == Material.GLOW_ITEM_FRAME;
            if (!painting && !frame) {
                return;
            }
            if (!Access.can(player, Capability.DECOR)) {
                return;
            }
            Instance instance = event.getInstance();
            Direction facing = event.getBlockFace().toDirection();
            if (painting && !facing.horizontal()) {
                return;
            }
            if (EntityLimits.hangingsFull(instance)) {
                refuse(player);
                return;
            }
            BlockVec anchor = event.getBlockPosition().relative(event.getBlockFace());
            boolean placed = painting
                    ? hangPainting(instance, anchor, facing)
                    : hangFrame(instance, anchor, facing, material == Material.GLOW_ITEM_FRAME);
            if (!placed) {
                return;
            }
            event.setCancelled(true);
            event.setBlockingItemUse(true);
            consumeOne(player, held);
        });
    }

    private static boolean hangPainting(Instance instance, BlockVec anchor, Direction facing) {
        RegistryKey<PaintingVariant> variant = Hangings.pickVariant(instance, anchor, facing);
        if (variant == null) {
            return false;
        }
        Painting art = new Painting(variant, facing, anchor);
        Pos at = art.placement();
        if (LOGGER.isDebugEnabled()) {
            StringBuilder backing = new StringBuilder();
            for (BlockVec cell : art.cells()) {
                BlockVec wall = new BlockVec(cell.blockX() - facing.normalX(),
                        cell.blockY() - facing.normalY(), cell.blockZ() - facing.normalZ());
                backing.append(' ').append(wall.blockX()).append(',').append(wall.blockY())
                        .append(',').append(wall.blockZ()).append('=')
                        .append(instance.getBlock(wall).key().value());
            }
            LOGGER.debug("Hung {} {}x{} anchor {},{},{} facing {}; backing:{}",
                    variant.name(), art.width(), art.height(),
                    anchor.blockX(), anchor.blockY(), anchor.blockZ(), facing, backing);
        }
        art.setInstance(instance, at);
        instance.playSound(Sound.sound(SoundEvent.ENTITY_PAINTING_PLACE, Sound.Source.BLOCK, 1f, 1f),
                at.x(), at.y(), at.z());
        return true;
    }

    private static boolean hangFrame(Instance instance, BlockVec anchor, Direction facing, boolean glowing) {
        if (!Hangings.fits(instance, anchor, facing, 1, 1)
                || Hangings.blocked(instance, anchor, facing, 1, 1)) {
            return false;
        }
        ItemFrame frame = new ItemFrame(glowing, facing, anchor);
        Pos at = frame.placement();
        frame.setInstance(instance, at);
        instance.playSound(Sound.sound(
                        glowing ? SoundEvent.ENTITY_GLOW_ITEM_FRAME_PLACE : SoundEvent.ENTITY_ITEM_FRAME_PLACE,
                        Sound.Source.BLOCK, 1f, 1f),
                at.x(), at.y(), at.z());
        return true;
    }

    private static void refuse(Player player) {
        long now = System.currentTimeMillis();
        Long last = player.getTag(LAST_REFUSAL);
        if (last != null && now - last < REFUSAL_COOLDOWN_MS) {
            return;
        }
        player.setTag(LAST_REFUSAL, now);
        Sounds.fail(player);
        Msg.fail(player, Strings.text("decoration.hanging-placement.limit",
                "max", EntityLimits.MAX_HANGINGS));
    }

    private static void consumeOne(Player player, ItemStack held) {
        if (player.getGameMode() == GameMode.CREATIVE) {
            return;
        }
        player.setItemInMainHand(held.amount() <= 1 ? ItemStack.AIR : held.withAmount(held.amount() - 1));
    }
}
