package com.mythicmc.sandboxmc.plot;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.worldgen.SandboxWorld;
import com.mythicmc.sandboxmc.worldgen.WorldStore;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.Player;
import net.minestom.server.event.trait.InventoryEvent;
import net.minestom.server.inventory.AbstractInventory;
import net.minestom.server.instance.Instance;

/**
 * The one place that answers "which plot is this?", and the only door to a {@link PlotContext}. Resolution is by instance and never null: an unrecognised instance is {@link PlotId#OUTSIDE}, a scope like any other.
 */
public final class Plots {

    private static HouseManager houses;

    private Plots() {
    }

    /**
     * Call once from boot before any listener asks for a scope. The world store is read from {@link SandboxServices} on demand since worlds are installed later and may be absent.
     */
    public static void install(HouseManager houseManager) {
        houses = houseManager;
    }

    public static PlotId of(Instance instance) {
        if (instance == null) {
            return PlotId.OUTSIDE;
        }
        if (houses != null) {
            House house = houses.byInstance(instance);
            if (house != null) {
                return PlotId.house(house.owner(), house.slot());
            }
        }
        WorldStore worlds = SandboxServices.worlds();
        if (worlds != null) {
            SandboxWorld world = worlds.byInstance(instance);
            if (world != null) {
                return PlotId.world(world.id());
            }
        }
        return PlotId.OUTSIDE;
    }

    public static PlotId of(Entity entity) {
        return entity == null ? PlotId.OUTSIDE : of(entity.getInstance());
    }

    /**
     * The gate for {@code player}, bound to the plot they stand in right now. A context is a view: resolve at the top of the work, never cache it in a field. Null if the player is in no instance yet (mid-login).
     */
    public static PlotContext context(Player player) {
        if (player == null) {
            return null;
        }
        Instance instance = player.getInstance();
        return instance == null ? null : new PlotContext(player, instance, of(instance));
    }

    /** World-driven spawn with no player behind it (a falling block): lands in the instance the block left. */
    public static void spawnFrom(Instance source, Entity entity, Pos at) {
        entity.setInstance(source, at);
    }

    /** The window an inventory event is about. A player's own inventory still goes through {@link PlotContext#inventory()}. */
    public static AbstractInventory window(InventoryEvent event) {
        return event.getInventory();
    }

    public static House houseOf(PlotId plot) {
        if (houses == null || plot == null || plot.kind() != PlotId.Kind.HOUSE) {
            return null;
        }
        return houses.loadedHouse(plot.owner(), plot.slot());
    }
}
