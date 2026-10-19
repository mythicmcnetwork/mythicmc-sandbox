package com.mythicmc.sandboxmc.hologram;

import com.mythicmc.sandboxmc.menu.HologramMenu;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.player.PlayerEntityInteractEvent;

/**
 * An owner shift-right-clicks a hologram to open its {@link HologramMenu} (same gesture as the NPC editor). The click lands on the invisible {@link HologramEntity.Hitbox}, which back-references the hologram.
 */
public final class HologramListener {

    public static void register() {
        MinecraftServer.getGlobalEventHandler().addListener(PlayerEntityInteractEvent.class, event -> {
            if (event.getHand() != PlayerHand.MAIN) {
                return; // gate to the main hand so the packet isn't handled twice
            }
            if (!(event.getTarget() instanceof HologramEntity.Hitbox hitbox)) {
                return;
            }
            Player player = event.getPlayer();
            if (player.isSneaking() && owns(player)) {
                new HologramMenu(hitbox.owner()).open(player);
            }
        });
    }

    /** True when the player may decorate where they stand: owner, admin, or a member granted DECOR. */
    private static boolean owns(Player player) {
        return Access.can(player, Capability.DECOR);
    }

    private HologramListener() {
    }
}
