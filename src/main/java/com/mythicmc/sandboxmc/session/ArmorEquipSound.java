package com.mythicmc.sandboxmc.session;

import com.mythicmc.sandboxmc.build.masks.MaskItem;
import com.mythicmc.sandboxmc.plot.Plots;
import net.kyori.adventure.sound.Sound;
import net.minestom.server.MinecraftServer;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.inventory.CreativeInventoryActionEvent;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.event.item.EntityEquipEvent;
import net.minestom.server.event.player.PlayerUseItemEvent;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.component.Equippable;
import net.minestom.server.tag.Tag;

/**
 * Minestom plays no equip sound. EntityEquipEvent also fires when the server restores an inventory
 * (joining, crossing plots), so the sound plays only in the tick of the player's own click or use.
 * Mask items play their own sound in MasksListener.
 */
public final class ArmorEquipSound {

    private static final Tag<Long> ACTED_TICK = Tag.Long("armor_equip_acted_tick").defaultValue(-1L);

    private ArmorEquipSound() {
    }

    public static void register() {
        GlobalEventHandler events = MinecraftServer.getGlobalEventHandler();
        events.addListener(InventoryPreClickEvent.class, event -> acted(event.getPlayer()));
        events.addListener(CreativeInventoryActionEvent.class, event -> acted(event.getPlayer()));
        events.addListener(PlayerUseItemEvent.class, event -> acted(event.getPlayer()));

        events.addListener(EntityEquipEvent.class, event -> {
            if (!(event.getEntity() instanceof Player player)
                    || player.getTag(ACTED_TICK) != player.getAliveTicks()
                    || player.getGameMode() == GameMode.SPECTATOR
                    || !event.getSlot().isArmor()) {
                return;
            }
            ItemStack item = event.getEquippedItem();
            Equippable equippable = item.get(DataComponents.EQUIPPABLE);
            if (equippable == null || equippable.equipSound() == null
                    || item.isSimilar(player.getEquipment(event.getSlot()))
                    || MaskItem.get(item) != null) {
                return;
            }
            Plots.context(player).playSound(
                    Sound.sound(equippable.equipSound(), Sound.Source.PLAYER, 1f, 1f), player.getPosition());
        });
    }

    private static void acted(Player player) {
        player.setTag(ACTED_TICK, player.getAliveTicks());
    }
}
