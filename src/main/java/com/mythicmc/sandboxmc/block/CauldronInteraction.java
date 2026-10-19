package com.mythicmc.sandboxmc.block;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.worldgen.SandboxWorld;
import net.kyori.adventure.sound.Sound;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.player.PlayerBlockInteractEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.List;

/**
 * Bucket fill and empty for cauldrons. Must register before {@code MinestomFluids.enableFluids()} so it cancels the
 * click before the fluid engine's bucket handler.
 */
public final class CauldronInteraction {

    private record Swap(Block result, Material give, SoundEvent sound) { }

    /**
     * One direction of the table. {@code needsFull}: water and powder snow only fill a bucket from a level=3 cauldron;
     * lava has no levels.
     */
    private record Fluid(Block cauldron, Material bucket, SoundEvent fillSound, SoundEvent emptySound,
                         boolean needsFull) { }

    private static final List<Fluid> FLUIDS = List.of(
            new Fluid(Block.WATER_CAULDRON.withProperty("level", "3"), Material.WATER_BUCKET,
                    SoundEvent.ITEM_BUCKET_FILL, SoundEvent.ITEM_BUCKET_EMPTY, true),
            new Fluid(Block.LAVA_CAULDRON, Material.LAVA_BUCKET,
                    SoundEvent.ITEM_BUCKET_FILL_LAVA, SoundEvent.ITEM_BUCKET_EMPTY_LAVA, false),
            new Fluid(Block.POWDER_SNOW_CAULDRON.withProperty("level", "3"), Material.POWDER_SNOW_BUCKET,
                    SoundEvent.ITEM_BUCKET_FILL_POWDER_SNOW, SoundEvent.ITEM_BUCKET_EMPTY_POWDER_SNOW, true));

    private CauldronInteraction() {
    }

    private static Swap swapFor(Block clicked, Material held) {
        if (clicked.compare(Block.CAULDRON, Block.Comparator.ID)) {
            return FLUIDS.stream()
                    .filter(fluid -> held.equals(fluid.bucket()))
                    .findFirst()
                    .map(fluid -> new Swap(fluid.cauldron(), Material.BUCKET, fluid.emptySound()))
                    .orElse(null);
        }
        if (!held.equals(Material.BUCKET)) {
            return null;
        }
        return FLUIDS.stream()
                .filter(fluid -> clicked.compare(fluid.cauldron(), Block.Comparator.ID))
                .filter(fluid -> !fluid.needsFull() || "3".equals(clicked.getProperty("level")))
                .findFirst()
                .map(fluid -> new Swap(Block.CAULDRON, fluid.bucket(), fluid.fillSound()))
                .orElse(null);
    }

    public static void register() {
        MinecraftServer.getGlobalEventHandler().addListener(PlayerBlockInteractEvent.class, event -> {
            if (event.isCancelled() || event.getHand() != PlayerHand.MAIN) {
                return;
            }
            Block clicked = event.getBlock();
            String key = clicked.key().value();
            if (!key.endsWith("cauldron")) {
                return;
            }
            Player player = event.getPlayer();
            Material held = player.getItemInMainHand().material();

            Swap swap = swapFor(clicked, held);
            if (swap == null) {
                return;
            }
            Block result = swap.result();
            Material give = swap.give();
            SoundEvent sound = swap.sound();
            if (!Access.can(player, Capability.BUILD)) {
                return;
            }

            BlockVec pos = event.getBlockPosition();
            Instance instance = event.getInstance();
            SandboxWorld world = SandboxServices.worlds() == null ? null
                    : SandboxServices.worlds().byInstance(instance);
            if (world != null) {
                if (!world.applyEdit(player, pos.blockX(), pos.blockY(), pos.blockZ(), result)) {
                    return;
                }
            } else {
                instance.setBlock(pos, result);
            }
            event.setCancelled(true);
            event.setBlockingItemUse(true);
            if (player.getGameMode() != GameMode.CREATIVE) {
                player.setItemInMainHand(ItemStack.of(give));
            }
            instance.playSound(Sound.sound(sound, Sound.Source.BLOCK, 1.0f, 1.0f),
                    pos.blockX() + 0.5, pos.blockY() + 0.5, pos.blockZ() + 0.5);
        });
    }
}
