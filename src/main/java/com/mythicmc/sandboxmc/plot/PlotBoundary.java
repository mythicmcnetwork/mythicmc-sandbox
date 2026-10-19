package com.mythicmc.sandboxmc.plot;

import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.cinematic.CinematicPlayback;
import com.mythicmc.sandboxmc.permission.Capability;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.instance.AddEntityToInstanceEvent;
import net.minestom.server.event.player.AsyncPlayerConfigurationEvent;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.inventory.PlayerInventory;
import net.minestom.server.item.ItemStack;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What happens when a player crosses out of one plot into another: the single owner of per-plot player state, so new state can't start out leaking.
 * Items are per plot (including a player's own sandboxes): leaving banks the hands under that plot's key, arriving unpacks what was last held there. Guests (no {@link Capability#BUILD}) arrive empty-handed and bank nothing; their real items and gamemode go to {@link #stashedItems}/{@link #stashedGamemode}.
 * Potion effects clear on every crossing (the destination's on_join reapplies). Gamemode is restored for a guest on the way out; inside a plot it belongs to GameRuleService.
 * Snapshot early, decide late: items and gamemode are captured synchronously, the decision waits a tick so {@link Access} resolves against the arrival world. Otherwise GameRuleService's guest gamemode could be banked as the real one.
 */
public final class PlotBoundary {

    private record Stash(ItemStack[] items, GameMode gameMode) { }

    private record Presence(PlotId plot, boolean canBuild) { }

    private static final Map<UUID, Presence> present = new ConcurrentHashMap<>();
    private static final Map<UUID, Stash> stashed = new ConcurrentHashMap<>();

    private static PlotInventories inventories;
    private static boolean registered = false;

    private PlotBoundary() {
    }

    /**
     * Call once at startup, before GameRuleService (capture the real gamemode before guest mode overwrites it), SandboxHotbar (re-give the menu star after the swap) and PlayerProfiles (a disconnect banks real state before the save reads it).
     */
    public static void register(GlobalEventHandler events, PlotInventories store) {
        if (registered) {
            return;
        }
        registered = true;
        inventories = store;

        // Read banked plot inventories on the async configuration thread so later crossings are map lookups, not tick disk I/O.
        events.addListener(AsyncPlayerConfigurationEvent.class,
                event -> store.load(event.getPlayer().getUuid()));

        events.addListener(AddEntityToInstanceEvent.class, event -> {
            if (!(event.getEntity() instanceof Player player)) {
                return;
            }
            PlotId arriving = Plots.of(event.getInstance());
            Stash snapshot = new Stash(player.getInventory().getItemStacks().clone(), CinematicPlayback.modeOutsidePlayback(player));
            player.scheduler().scheduleNextTick(() -> cross(player, arriving, snapshot));
        });

        // Leaving the server is a crossing out of the last plot; register before PlayerProfiles so its save reads real state.
        events.addListener(PlayerDisconnectEvent.class, event -> {
            Player player = event.getPlayer();
            depart(player, player.getInventory().getItemStacks().clone());
            restoreStash(player);
            present.remove(player.getUuid());
            store.flush(player.getUuid());
        });
    }

    private static void cross(Player player, PlotId arriving, Stash snapshot) {
        UUID uuid = player.getUuid();

        depart(player, snapshot.items());

        // The destination's on_join re-applies its effects next tick.
        player.clearEffects();

        boolean canBuild = Access.can(player, Capability.BUILD);
        present.put(uuid, new Presence(arriving, canBuild));

        if (canBuild) {
            restoreStash(player);
            fill(player, inventories.read(uuid, arriving, player.getInventory().getSize()));
        } else {
            stashed.putIfAbsent(uuid, snapshot);
            player.closeInventory();
            player.getInventory().clear();
        }
    }

    /**
     * Banks each online builder's live inventory into the store. The store otherwise only learns it on a
     * crossing or disconnect, so autosave and shutdown would flush the copy from when they arrived.
     */
    public static void bankOnline(Collection<Player> players) {
        for (Player player : players) {
            depart(player, player.getInventory().getItemStacks().clone());
        }
    }

    private static void depart(Player player, ItemStack[] items) {
        Presence was = present.get(player.getUuid());
        // A guest banks nothing: their hands are the empty ones we gave them, and writing those would invent an inventory.
        if (was == null || !was.canBuild() || inventories == null) {
            return;
        }
        inventories.write(player.getUuid(), was.plot(), items);
    }

    private static void fill(Player player, ItemStack[] items) {
        PlayerInventory inventory = player.getInventory();
        player.closeInventory();
        inventory.clear();
        int max = Math.min(inventory.getSize(), items.length);
        for (int slot = 0; slot < max; slot++) {
            if (items[slot] != null && !items[slot].isAir()) {
                inventory.setItemStack(slot, items[slot]);
            }
        }
    }

    private static void restoreStash(Player player) {
        Stash stash = stashed.remove(player.getUuid());
        if (stash == null) {
            return;
        }
        fill(player, stash.items());
        player.setGameMode(stash.gameMode());
    }

    /**
     * The player's real inventory if standing in a plot they may not build in, else null. Persistence must read this, not the live inventory: autosave and shutdown flush also run for online visitors, whose hands are empty by design.
     */
    public static ItemStack[] stashedItems(UUID uuid) {
        Stash stash = uuid == null ? null : stashed.get(uuid);
        return stash == null ? null : stash.items();
    }

    public static GameMode stashedGamemode(UUID uuid) {
        Stash stash = uuid == null ? null : stashed.get(uuid);
        return stash == null ? null : stash.gameMode();
    }

}
