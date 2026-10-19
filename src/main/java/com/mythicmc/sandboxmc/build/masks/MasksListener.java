package com.mythicmc.sandboxmc.build.masks;

import com.mythicmc.sandboxmc.build.support.ArmorFamily;
import com.mythicmc.sandboxmc.build.events.EventHandler;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import net.minestom.server.entity.EquipmentSlot;
import net.minestom.server.entity.Player;
import net.minestom.server.event.item.EntityEquipEvent;
import net.minestom.server.item.ItemStack;

public class MasksListener {
    @EventHandler
    public void onEquip(EntityEquipEvent event) {
        if (!(event.getEntity() instanceof Player p)) {
            return;
        }
        BuildPlayer player = BuildPlayer.of(p);
        if (player.getAliveTicks() < 20) {
            return;
        }

        ItemStack item = event.getEquippedItem();
        MaskItem maskItem = MaskItem.get(item);
        if (maskItem == null) {
            return;
        }

        EquipmentSlot slot = event.getSlot();
        if (!slot.isArmor()) {
            return;
        }

        ArmorFamily armorFamily = ArmorFamily.get(item);
        if (armorFamily != null) {
            player.playSound(armorFamily.equipSound(), 0.85 + maskItem.getMasks().size() * 0.1);
        }
    }
}
