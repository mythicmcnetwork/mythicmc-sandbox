package com.mythicmc.sandboxmc.session;

import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import net.minestom.server.MinecraftServer;
import net.minestom.server.event.player.PlayerBlockBreakEvent;
import net.minestom.server.event.player.PlayerBlockPlaceEvent;

/**
 * Cancels block place/break for a player without Capability.BUILD where they stand. The other half of
 * guest mode (no build menu) is in SandboxHotbar and /sandboxmenu via Capability.OPEN_MENU.
 */
public final class VisitGuard {

    private static boolean registered = false;

    public static void register() {
        if (registered) return;
        registered = true;

        var events = MinecraftServer.getGlobalEventHandler();
        events.addListener(PlayerBlockPlaceEvent.class, event -> {
            if (!Access.can(event.getPlayer(), Capability.BUILD)) {
                event.setCancelled(true);
            }
        });
        events.addListener(PlayerBlockBreakEvent.class, event -> {
            if (Access.can(event.getPlayer(), Capability.BUILD)) {
                return;
            }
            // A wired breakable trigger block is meant to be broken by guests; defer to
            // BlockTriggerRuntime#wiredBreakable.
            if (com.mythicmc.sandboxmc.blocktrigger.BlockTriggerRuntime.wiredBreakable(
                    event.getPlayer(), event.getBlockPosition())) {
                return;
            }
            // A mine: the region's Visitor Mining flag lets guests dig.
            if (com.mythicmc.sandboxmc.region.RegionEnforcement.visitorMayBreak(
                    event.getPlayer(), event.getBlockPosition())) {
                return;
            }
            event.setCancelled(true);
        });
    }

    private VisitGuard() {
    }
}
