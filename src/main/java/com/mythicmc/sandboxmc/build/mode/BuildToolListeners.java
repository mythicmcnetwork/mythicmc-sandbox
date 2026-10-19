package com.mythicmc.sandboxmc.build.mode;

import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.ChestMenuListeners;




import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.event.item.ItemDropEvent;
import net.minestom.server.event.instance.AddEntityToInstanceEvent;
import net.minestom.server.event.player.PlayerBlockBreakEvent;
import net.minestom.server.event.player.PlayerBlockInteractEvent;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.event.player.PlayerHandAnimationEvent;
import net.minestom.server.event.player.PlayerUseItemEvent;
import net.minestom.server.event.server.ServerTickMonitorEvent;
import java.util.UUID;

/** Event routing for the build tools. */
public final class BuildToolListeners {
    private static final ChestMenuListeners MENUS = new ChestMenuListeners();
    private static final com.mythicmc.sandboxmc.build.menu.SwapListener SWAP =
            new com.mythicmc.sandboxmc.build.menu.SwapListener(BuildMode.tools());

    private BuildToolListeners() {}

    public static void register() {
        // Sign inputs submit ClientUpdateSignPacket; without this handler the typed text is discarded.
        MinecraftServer.getPacketListenerManager().setPlayListener(
                net.minestom.server.network.packet.client.play.ClientUpdateSignPacket.class,
                new com.mythicmc.sandboxmc.core.gui.signui.SignUxListener());
        GlobalEventHandler events = MinecraftServer.getGlobalEventHandler();

        events.addListener(PlayerDisconnectEvent.class, event -> {
            UUID id = event.getPlayer().getUuid();
            BuildMode.disconnect(event.getPlayer());
            com.mythicmc.sandboxmc.core.gui.signui.SignUX.clearPending(id);
            BuildPlayer.remove(id);
        });
        // Build state belongs to one world; /visit and /sandbox switch instances without disconnecting.
        events.addListener(AddEntityToInstanceEvent.class, event -> {
            if (!(event.getEntity() instanceof Player player)) {
                return;
            }
            BuildMode.onInstanceChange(player);
        });
        events.addListener(PlayerBlockBreakEvent.class, event -> {
            if (!BuildMode.canEdit(event.getPlayer())) {
                return;
            }
            BuildMode.tools().onBreak(event);
        });
        events.addListener(PlayerBlockInteractEvent.class, event -> {
            if (!BuildMode.canEdit(event.getPlayer())) {
                return;
            }
            BuildMode.tools().onUseOnBlock(event);
        });
        // Block-material tools must not place a block when right clicked.
        events.addListener(net.minestom.server.event.player.PlayerBlockPlaceEvent.class, event -> {
            if (BuildMode.tools().get(event.getPlayer().getItemInMainHand()) != null) {
                event.setCancelled(true);
            }
        });
        events.addListener(PlayerUseItemEvent.class, event -> {
            if (!BuildMode.canEdit(event.getPlayer())) {
                return;
            }
            BuildMode.tools().onUseAir(event);
        });
        events.addListener(PlayerHandAnimationEvent.class, event -> {
            if (!BuildMode.canEdit(event.getPlayer())) {
                return;
            }
            BuildMode.tools().onAnim(event);
        });
        // event.getInventory() identifies the clicked GUI, not a mutable player inventory.
        events.addListener(InventoryPreClickEvent.class, event -> {
            if (event.getInventory() instanceof ChestMenuInv || event.getPlayer().getOpenInventory() instanceof ChestMenuInv) {
                MENUS.onInventoryClick(event);
                return;
            }
            if (BuildMode.canEdit(event.getPlayer())) {
                BuildMode.tools().onClickItem(event);
            }
        });
        // Tools are configured items; dropping one would lose its settings.
        events.addListener(ItemDropEvent.class, event -> {
            if (BuildMode.tools().get(event.getItemStack()) != null) {
                event.setCancelled(true);
            }
        });
        events.addListener(net.minestom.server.event.player.PlayerSwapItemEvent.class, event -> {
            if (BuildMode.canEdit(event.getPlayer())) {
                SWAP.onSwapOutsideMenu(event);
            }
        });
        events.addListener(ServerTickMonitorEvent.class, event -> {
            for (Player player : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                // Re-asks Access every tick, so a revoked grant ends the tools at once.
                BuildMode.tick(player);
            }
        });

        // Registered after the tool listeners so cancelled tool clicks are not misclassified as hand edits.
        com.mythicmc.sandboxmc.build.events.AnnotationEventsRegisterer annotated =
                new com.mythicmc.sandboxmc.build.events.AnnotationEventsRegisterer(events);
        annotated.register(new com.mythicmc.sandboxmc.build.blockedits.PlayerBlockEditListener());
        annotated.register(new com.mythicmc.sandboxmc.build.masks.MasksListener());
        annotated.register(new com.mythicmc.sandboxmc.build.vanilla.BlockPickingListener());

        events.addListener(com.mythicmc.sandboxmc.build.blockedits.byhand.CreativeBlockPlacedByHandEvent.class,
                event -> {
                    if (BuildMode.canEdit(event.getPlayer())) {
                        BuildPlayer.of(event.getPlayer()).getChangesByHand().onPlace(event);
                    }
                });
        events.addListener(com.mythicmc.sandboxmc.build.blockedits.byhand.CreativeBlockBrokenByHandEvent.class,
                event -> {
                    if (BuildMode.canEdit(event.getPlayer())) {
                        BuildPlayer.of(event.getPlayer()).getChangesByHand().onBreak(event);
                    }
                });
        events.addListener(net.minestom.server.event.inventory.InventoryOpenEvent.class, event -> {
            if (BuildMode.canEdit(event.getPlayer())) {
                BuildPlayer.of(event.getPlayer()).getChangesByHand().onInvOpen(event);
            }
        });
        events.addListener(com.mythicmc.sandboxmc.build.jobs.BlocksJobQueuedEvent.class, event -> {
            if (BuildMode.canEdit(event.getPlayer())) {
                BuildPlayer.of(event.getPlayer()).getChangesByHand().onBlocksJob(event);
            }
        });
    }
}
