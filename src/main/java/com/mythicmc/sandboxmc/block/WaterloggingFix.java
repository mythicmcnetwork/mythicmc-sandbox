package com.mythicmc.sandboxmc.block;

import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.instance.Instance;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.player.PlayerBlockInteractEvent;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

/**
 * Waterlogging with a water bucket. The library places via placeBlock, which runs placement rules, so a slab doubled
 * instead of waterlogging.
 */
public final class WaterloggingFix {

    private WaterloggingFix() {
    }

    /** Must be registered BEFORE {@code MinestomFluids.enableFluids()}, or the library wins the click. */
    public static void register() {
        MinecraftServer.getGlobalEventHandler().addListener(PlayerBlockInteractEvent.class, event -> {
            if (event.isCancelled() || event.getHand() != PlayerHand.MAIN) {
                return;
            }
            Player player = event.getPlayer();
            // VisitGuard does not cover interact events.
            if (!Access.can(player, Capability.BUILD)) {
                return;
            }
            ItemStack held = player.getItemInMainHand();
            if (!held.material().equals(Material.WATER_BUCKET)) {
                return;
            }
            Block clicked = event.getBlock();
            String waterlogged = clicked.getProperty("waterlogged");
            if (waterlogged == null || waterlogged.equals("true")) {
                return;
            }

            event.setCancelled(true);
            event.setBlockingItemUse(true);
            if (!set(player, event.getInstance(), event.getBlockPosition(), clicked.withProperty("waterlogged", "true"))) {
                return;
            }

            if (player.getGameMode() != GameMode.CREATIVE) {
                player.setItemInMainHand(ItemStack.of(Material.BUCKET));
            }
        });
    }

    /** Through BlockEdits, so a shared world's edit persists; false when it is protected. */
    private static boolean set(Player player, Instance instance, BlockVec pos, Block block) {
        return BlockEdits.set(player, instance, pos, block);
    }
}
