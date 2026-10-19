package com.mythicmc.sandboxmc.plot;

import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.item.PickupItemEvent;
import net.minestom.server.inventory.TransactionOption;
import net.minestom.server.item.ItemStack;
import net.minestom.server.network.packet.server.play.CollectItemPacket;

/** Minestom deletes a picked-up item and leaves the inventory to us: it goes into this plot's inventory. */
public final class ItemPickup {
    private ItemPickup() {}

    /** After every listener that may cancel a pickup (RegionEnforcement), or a refused item would be duplicated. */
    public static void register(GlobalEventHandler events) {
        events.addListener(PickupItemEvent.class, event -> {
            if (event.isCancelled() || !(event.getLivingEntity() instanceof Player player)) return;
            PlotContext context = Plots.context(player);
            if (context == null) {
                event.setCancelled(true);
                return;
            }
            ItemStack stack = event.getItemStack();
            ItemStack remainder = context.inventory().addItemStack(stack, TransactionOption.ALL);
            if (remainder.isAir()) return;
            // A full inventory takes what fits and leaves the rest on the ground.
            event.setCancelled(true);
            int collected = stack.amount() - remainder.amount();
            if (collected > 0) {
                event.getItemEntity().sendPacketToViewers(new CollectItemPacket(
                        event.getItemEntity().getEntityId(), player.getEntityId(), collected));
                event.getItemEntity().setItemStack(remainder);
            }
        });
    }
}
