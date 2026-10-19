package com.mythicmc.sandboxmc.build.vanilla;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;

import com.mythicmc.sandboxmc.build.events.EventHandler;
import com.mythicmc.sandboxmc.build.CreativeInstance;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.event.player.PlayerPickBlockEvent;
import net.minestom.server.instance.block.Block;
import net.minestom.server.inventory.PlayerInventory;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;


public class BlockPickingListener {
    // from https://gist.github.com/mworzala/f478fb90fb65803648e3015b5ce3d88b found on Minestom discord
    @EventHandler
    public void onPickBlock(PlayerPickBlockEvent event) {
        Player mcPlayer = event.getPlayer();
        if (mcPlayer.getGameMode() != GameMode.CREATIVE) return;
        if (! (mcPlayer.getInstance() instanceof CreativeInstance instance)) return;
        BuildPlayer player = BuildPlayer.of(mcPlayer);

        Block block = event.getBlock();
        Material material = Material.fromKey(block.key());
        if (material == null) {
            player.sendPit(NamedTextColor.RED, Strings.text("build.vanilla.block-picking-listener.subject"),
                    MiniText.mm(Strings.text("build.vanilla.block-picking-listener.message")));
            player.playSound(SoundEvent.BLOCK_BAMBOO_WOOD_PRESSURE_PLATE_CLICK_OFF, 0.5, 0.45);
            return;
        }
        ItemStack itemStack = ItemStack.of(material);

        PlayerInventory inventory = player.getInventory();

        for (int i = 0; i < 9; i++) {
            if (!inventory.getItemStack(i).isSimilar(itemStack))
                continue;
            player.setHeldItemSlot((byte) i);
            break;
        }

        int targetSlot = player.getHeldSlot();
        ItemStack targetItem = inventory.getItemStack(targetSlot);
        if (targetItem.isSimilar(itemStack)) return;
        if (!targetItem.isAir()) {
            for (int i = 0; i < 9; i++) {
                if (inventory.getItemStack(i).isAir()) {
                    targetSlot = i;
                    break;
                }
            }
        }

        int existingSlot = -1;
        for (int i = 9; i < inventory.getSize(); i++) {
            if (inventory.getItemStack(i).isSimilar(itemStack)) {
                existingSlot = i;
                break;
            }
        }

        if (existingSlot != -1) {
            ItemStack existingItem = inventory.getItemStack(existingSlot);
            inventory.setItemStack(existingSlot, itemStack);
            inventory.setItemStack(targetSlot, existingItem);
        } else {
            inventory.setItemStack(targetSlot, itemStack);
            if (targetSlot != player.getHeldSlot()) {
                player.setHeldItemSlot((byte) targetSlot);
            }
        }
    }
}
