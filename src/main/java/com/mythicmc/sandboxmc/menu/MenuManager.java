package com.mythicmc.sandboxmc.menu;

import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryCloseEvent;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.inventory.click.Click;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Cancels every menu click and routes it to the player's open Menu. Tracking is dropped once the tracked menu is no longer the open inventory,
 * because Player.openInventory swaps it without an InventoryCloseEvent and the cancel would swallow every later click.
 */
public final class MenuManager {

    private MenuManager() {}

    // Player -> the Menu they currently have open. Touched from event threads.
    private static final Map<UUID, Menu> OPEN = new ConcurrentHashMap<>();

    private static boolean registered = false;

    public static void register() {
        if (registered) return;
        registered = true;

        var events = MinecraftServer.getGlobalEventHandler();

        // A player with no tracked Menu is in a real inventory (container, anvil); leave their clicks alone.
        events.addListener(InventoryPreClickEvent.class, event -> {
            Player player = event.getPlayer();
            Menu menu = OPEN.get(player.getUuid());
            if (menu == null) {
                return;
            }
            // Player.openInventory swaps the open inventory WITHOUT an InventoryCloseEvent, so a menu button opening a
            // real inventory leaves this menu tracked. Forget it.
            if (player.getOpenInventory() != menu.getInventory()) {
                OPEN.remove(player.getUuid());
                return;
            }
            event.setCancelled(true);
            if (event.getInventory() == menu.getInventory()) {
                Click click = event.getClick();
                boolean rightClick = click instanceof Click.Right || click instanceof Click.RightShift;
                boolean shift = click instanceof Click.LeftShift || click instanceof Click.RightShift;
                menu.handleClick(event.getSlot(), event.getPlayer(), rightClick, shift);
            }
        });

        // Opening a menu from another fires a close for the old inventory after the new one is tracked, so only untrack
        // when the closing inventory is the tracked one.
        events.addListener(InventoryCloseEvent.class, event -> {
            var player = event.getPlayer();
            Menu menu = OPEN.get(player.getUuid());
            if (menu != null && event.getInventory() == menu.getInventory()) {
                OPEN.remove(player.getUuid());
                // Still tracked, so nothing opened over it: a genuine close. Fire the hook next tick (opening a menu
                // inside the close event is unsafe).
                Consumer<Player> onClose = menu.closeHandler();
                if (onClose != null) {
                    player.scheduler().scheduleNextTick(() -> onClose.accept(player));
                }
            }
        });

        // A disconnect need not fire an inventory close; drop the tracking or the entry outlives the player.
        events.addListener(PlayerDisconnectEvent.class,
                event -> OPEN.remove(event.getPlayer().getUuid()));
    }

    public static void track(Player player, Menu menu) {
        OPEN.put(player.getUuid(), menu);
    }
}
