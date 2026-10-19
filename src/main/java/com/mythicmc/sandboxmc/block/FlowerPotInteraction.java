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

import java.util.HashMap;
import java.util.Map;

/** Potting flowers, which Minestom and the library omit. */
public final class FlowerPotInteraction {

    private static final Map<Material, Block> POTTED = new HashMap<>();

    private FlowerPotInteraction() {
    }

    public static void register() {
        for (Block block : Block.values()) {
            String name = block.key().value();
            if (!name.startsWith("potted_")) {
                continue;
            }
            Material plant = Material.fromKey("minecraft:" + name.substring("potted_".length()));
            if (plant != null) {
                POTTED.put(plant, block);
            }
        }
        POTTED.put(Material.AZALEA, Block.POTTED_AZALEA_BUSH);
        POTTED.put(Material.FLOWERING_AZALEA, Block.POTTED_FLOWERING_AZALEA_BUSH);

        MinecraftServer.getGlobalEventHandler().addListener(PlayerBlockInteractEvent.class, event -> {
            if (event.isCancelled() || event.getHand() != PlayerHand.MAIN) {
                return;
            }
            Block clicked = event.getBlock();
            Player player = event.getPlayer();
            // VisitGuard does not cancel interact events, so a visitor could otherwise empty pots in someone else's
            // sandbox.
            if (!Access.can(player, Capability.BUILD)) {
                return;
            }
            ItemStack held = player.getItemInMainHand();

            if (clicked.compare(Block.FLOWER_POT)) {
                Block potted = POTTED.get(held.material());
                if (potted == null) {
                    return;
                }
                event.setCancelled(true);
                event.setBlockingItemUse(true);
                if (!set(player, event.getInstance(), event.getBlockPosition(), potted)) {
                    return;
                }
                if (player.getGameMode() != GameMode.CREATIVE) {
                    player.setItemInMainHand(held.consume(1));
                }
                return;
            }

            if (held.isAir() && clicked.key().value().startsWith("potted_")) {
                event.setCancelled(true);
                event.setBlockingItemUse(true);
                set(player, event.getInstance(), event.getBlockPosition(), Block.FLOWER_POT);
            }
        });
    }

    /** Through BlockEdits, so a shared world's edit persists; false when it is protected. */
    private static boolean set(Player player, Instance instance, BlockVec pos, Block block) {
        return BlockEdits.set(player, instance, pos, block);
    }
}
