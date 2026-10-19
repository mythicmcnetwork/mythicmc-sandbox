package com.mythicmc.sandboxmc.npc;

import com.mythicmc.sandboxmc.engine.trigger.BehaviourRuntime;
import com.mythicmc.sandboxmc.menu.NpcEditMenu;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.entity.EntityAttackEvent;
import net.minestom.server.event.player.PlayerEntityInteractEvent;
import net.minestom.server.item.Material;

/**
 * Handles clicks on an {@link Npc}: sneak-right-click opens the editor, right-click runs on_interact, left-click runs
 * on_attack. NPCs are invulnerable, so hits never hurt.
 */
public final class NpcListener {

    public static void register() {
        var events = MinecraftServer.getGlobalEventHandler();
        events.addListener(PlayerEntityInteractEvent.class, event -> {
            if (event.getHand() != PlayerHand.MAIN) {
                return;
            }
            if (!(event.getTarget() instanceof Npc npc)) {
                return;
            }
            Player player = event.getPlayer();
            // A water bucket on a water-mob NPC makes the client predict a mob-bucket scoop and hide it; the server
            // never removes it, so re-send the spawn packets next tick.
            if (isBucket(player.getItemInMainHand().material())) {
                player.scheduler().scheduleNextTick(() -> npc.updateNewViewer(player));
            }
            if (player.isSneaking() && owns(player)) {
                new NpcEditMenu(npc).open(player);
            } else {
                BehaviourRuntime.onInteract(npc, player);
            }
        });
        events.addListener(EntityAttackEvent.class, event -> {
            if (event.getTarget() instanceof Npc npc && event.getEntity() instanceof Player player) {
                BehaviourRuntime.onAttack(npc, player);
            }
        });
    }

    private static boolean isBucket(Material material) {
        return material == Material.WATER_BUCKET
                || material == Material.BUCKET
                || material == Material.LAVA_BUCKET
                || material == Material.POWDER_SNOW_BUCKET;
    }

    private static boolean owns(Player player) {
        return Access.can(player, Capability.NPCS);
    }

    private NpcListener() {
    }
}
