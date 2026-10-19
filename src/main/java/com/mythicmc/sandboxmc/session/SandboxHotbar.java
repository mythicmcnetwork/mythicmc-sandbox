package com.mythicmc.sandboxmc.session;

import com.mythicmc.sandboxmc.menu.HouseManageMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.VisitorSettingsMenu;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.plot.Plots;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.event.instance.AddEntityToInstanceEvent;
import net.minestom.server.event.inventory.CreativeInventoryActionEvent;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.event.item.ItemDropEvent;
import net.minestom.server.event.player.PlayerSpawnEvent;
import net.minestom.server.event.player.PlayerSwapItemEvent;
import net.minestom.server.event.player.PlayerUseItemEvent;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.tag.Tag;

/**
 * Un-droppable nether star pinned to slot 8, re-given on every PlayerSpawnEvent. The lock is a
 * MENU_ITEM tag checked by the drop/click guards; creative inventory edits bypass the click event, so
 * CreativeInventoryActionEvent gets its own guard that cancels copying the star and re-pins it next
 * tick. give() is reused by anything that wipes the inventory (e.g. /clear).
 */
public final class SandboxHotbar {

    // Far-right hotbar slot.
    private static final int SLOT = 8;
    private static final Tag<Boolean> MENU_ITEM = Tag.Boolean("sandbox_menu_item");

    private static boolean registered = false;

    public static void register() {
        if (registered) return;
        registered = true;

        var events = MinecraftServer.getGlobalEventHandler();

        events.addListener(PlayerSpawnEvent.class, event -> give(event.getPlayer()));

        // Next tick, so Access resolves against the world they have arrived in. Re-brands the item to
        // Sandbox Menu or Visitor's Menu.
        events.addListener(AddEntityToInstanceEvent.class, event -> {
            if (event.getEntity() instanceof Player player) {
                player.scheduler().scheduleNextTick(() -> give(player));
            }
        });

        // Not while visiting; the star does nothing in someone else's plot.
        events.addListener(PlayerUseItemEvent.class, event -> {
            if (event.getItemStack().hasTag(MENU_ITEM)) {
                event.setCancelled(true);
                Player player = event.getPlayer();
                if (!Access.can(player, Capability.OPEN_MENU)) {
                    VisitorSettingsMenu.openFor(player);
                    return;
                }
                openOwnerMenu(player);
            }
        });

        events.addListener(ItemDropEvent.class, event -> {
            if (event.getItemStack().hasTag(MENU_ITEM)) {
                event.setCancelled(true);
            }
        });

        events.addListener(PlayerSwapItemEvent.class, event -> {
            if (event.getMainHandItem().hasTag(MENU_ITEM) || event.getOffHandItem().hasTag(MENU_ITEM)) {
                event.setCancelled(true);
            }
        });

        // A number-key swap moves the hotbar item too, which is not the clicked one.
        events.addListener(InventoryPreClickEvent.class, event -> {
            boolean hotbarStar = event.getClick() instanceof Click.HotbarSwap swap
                    && Plots.context(event.getPlayer()).inventory().getItemStack(swap.hotbarSlot()).hasTag(MENU_ITEM);
            if (hotbarStar || event.getClickedItem().hasTag(MENU_ITEM)) {
                event.setCancelled(true);
            }
        });

        // The creative-action packet sidesteps the click event; re-pin next tick, after the packet has
        // applied.
        events.addListener(CreativeInventoryActionEvent.class, event -> {
            if (event.getClickedItem().hasTag(MENU_ITEM)) {
                event.setCancelled(true);
                return;
            }
            Player player = event.getPlayer();
            player.scheduler().scheduleNextTick(() -> {
                if (!player.getInventory().getItemStack(SLOT).hasTag(MENU_ITEM)) {
                    give(player);
                }
            });
        });
    }

    public static void openOwnerMenu(Player player) {
        new HouseManageMenu().open(player);
    }

    /** Other systems must not write over it. */
    public static int slot() {
        return SLOT;
    }

    public static void give(Player player) {
        player.getInventory().setItemStack(SLOT, menuItem(player));
    }

    // Both variants carry MENU_ITEM, so the lock and the right-click handler work for either.
    private static ItemStack menuItem(Player player) {
        boolean visitor = !Access.can(player, Capability.OPEN_MENU);
        // The glint makes it read as "not a tool" among build tools.
        ItemBuilder builder = visitor
                ? new ItemBuilder(Material.NETHER_STAR)
                        .glow(true)
                        .name(Strings.text(player, "session.sandbox-hotbar.visitor-menu.name"))
                        .lore(Strings.lines(player, "session.sandbox-hotbar.visitor-menu.lore").toArray(String[]::new))
                : new ItemBuilder(Material.NETHER_STAR)
                        .glow(true)
                        .name(Strings.text(player, "session.sandbox-hotbar.sandbox-menu.name"))
                        .lore(Strings.lines(player, "session.sandbox-hotbar.sandbox-menu.lore").toArray(String[]::new));
        return builder.build().withTag(MENU_ITEM, true);
    }

    private SandboxHotbar() {
    }
}
