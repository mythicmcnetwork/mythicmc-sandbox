package com.mythicmc.sandboxmc.core.gui;

import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.event.inventory.InventoryCloseEvent;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.click.Click;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The single global router for every {@link Menu}, the Minestom port of anubis-gui's
 * {@code Menus.enable()} + {@code MenuListener}. One {@link InventoryPreClickEvent} listener
 * cancels every menu click (these are display menus, not storage, so players must never pull
 * items out) and dispatches the clicked slot to the player's open menu; one
 * {@link InventoryCloseEvent} listener forgets the player when their menu closes.
 *
 * <p>Minestom has no plugin to hang a listener off, so call {@link #register()} once during
 * server startup instead of anubis's {@code Menus.enable(plugin)}. Without it, menus open but
 * clicks do nothing.</p>
 *
 * <pre>{@code
 * public static void main(String[] args) {
 *     MinecraftServer server = MinecraftServer.init();
 *     Menus.register();
 *     // ... your commands that open menus
 * }
 * }</pre>
 */
public final class Menus {

    private Menus() {
    }

    // Player -> the Menu they currently have open. Touched from event threads.
    private static final Map<UUID, Menu> OPEN = new ConcurrentHashMap<>();

    private static boolean registered = false;

    /** Wire up the global click/close listeners. Safe to call more than once. */
    public static synchronized void register() {
        if (registered) {
            return;
        }
        registered = true;

        var events = MinecraftServer.getGlobalEventHandler();

        // Lock every click while a menu is open, then route it. A player with no tracked menu
        // is in a real inventory (a container, an anvil), so their clicks are left alone.
        events.addListener(InventoryPreClickEvent.class, event -> {
            Menu menu = OPEN.get(event.getPlayer().getUuid());
            if (menu == null) {
                return;
            }
            // Cancel everything: shift-clicks, hotbar swaps and number keys could otherwise
            // move items into the menu.
            event.setCancelled(true);
            // Only act on clicks inside this exact menu's inventory, not the player's own.
            if (event.getInventory() != menu.inventory()) {
                return;
            }
            ClickType type = map(event.getClick());
            // A left-click on an item matching another slot makes the client send a synthetic
            // collect-to-cursor double-click; dispatching it would fire the same handler twice
            // and undo a toggle. The menu only wants the real click.
            if (type == ClickType.DOUBLE_CLICK) {
                return;
            }
            menu.dispatch(event.getSlot(), type);
        });

        // Drop the player's tracked menu when THAT menu closes. Opening one menu from another
        // fires a close for the old inventory after the new one is already tracked, so only
        // un-track when the closing inventory is the tracked one, otherwise chained opens
        // (pagination, sub-menus) would lose their routing.
        events.addListener(InventoryCloseEvent.class, event -> {
            Menu menu = OPEN.get(event.getPlayer().getUuid());
            if (menu != null && event.getInventory() == menu.inventory()) {
                OPEN.remove(event.getPlayer().getUuid());
            }
        });
    }

    /** Record the menu a player just opened so clicks can be routed to it. */
    static void track(Player player, Menu menu) {
        OPEN.put(player.getUuid(), menu);
    }

    /** Collapse Minestom's Click sealed types down to the cases a display menu cares about. */
    private static ClickType map(Click click) {
        if (click instanceof Click.LeftShift) {
            return ClickType.SHIFT_LEFT;
        }
        if (click instanceof Click.RightShift) {
            return ClickType.SHIFT_RIGHT;
        }
        if (click instanceof Click.Right) {
            return ClickType.RIGHT;
        }
        if (click instanceof Click.Left) {
            return ClickType.LEFT;
        }
        if (click instanceof Click.Middle) {
            return ClickType.MIDDLE;
        }
        if (click instanceof Click.Double) {
            return ClickType.DOUBLE_CLICK;
        }
        return ClickType.OTHER;
    }
}
