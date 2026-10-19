package com.mythicmc.sandboxmc.region;

import module java.base;

import com.mythicmc.sandboxmc.build.mode.BuildMode;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.EventCancel;
import com.mythicmc.sandboxmc.engine.trigger.ItemDropTrigger;
import com.mythicmc.sandboxmc.engine.trigger.ItemPickupTrigger;
import com.mythicmc.sandboxmc.engine.trigger.OnBlockBreakTrigger;
import com.mythicmc.sandboxmc.engine.trigger.OnBlockPlaceTrigger;
import com.mythicmc.sandboxmc.engine.trigger.OnInteractTrigger;
import com.mythicmc.sandboxmc.engine.trigger.PlayerDamageTrigger;
import com.mythicmc.sandboxmc.engine.trigger.PlayerDeathTrigger;
import com.mythicmc.sandboxmc.engine.trigger.RegionEnterTrigger;
import com.mythicmc.sandboxmc.engine.trigger.RegionLeaveTrigger;
import com.mythicmc.sandboxmc.engine.trigger.RegionWalkTrigger;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Point;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.entity.damage.Damage;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.entity.EntityDamageEvent;
import net.minestom.server.event.item.ItemDropEvent;
import net.minestom.server.event.item.PickupItemEvent;
import net.minestom.server.event.player.PlayerBlockBreakEvent;
import net.minestom.server.event.player.PlayerBlockInteractEvent;
import net.minestom.server.event.player.PlayerBlockPlaceEvent;
import net.minestom.server.event.player.PlayerDeathEvent;
import net.minestom.server.event.trait.CancellableEvent;
import net.minestom.server.item.ItemStack;

/**
 * Fires a region's event behaviours (block break/place, interact, damage, death, item drop/pickup) for every active
 * region at the spot, highest priority first. Registered after the guards and property listeners, so an event they
 * already cancelled never fires. A behaviour's cancel_event stops the event. Block events skip a builder editing in
 * creative: that is building, not playing.
 */
public final class RegionEvents {

    /** Every trigger a region behaviour can use, offered by the region behaviour picker. */
    public static final Set<String> TRIGGERS = Set.of(RegionEnterTrigger.ID, RegionLeaveTrigger.ID,
            RegionWalkTrigger.ID, OnBlockBreakTrigger.ID, OnBlockPlaceTrigger.ID, OnInteractTrigger.ID,
            PlayerDamageTrigger.ID, PlayerDeathTrigger.ID, ItemDropTrigger.ID, ItemPickupTrigger.ID);

    private static HouseManager houses;
    private static RegionServiceImpl regions;

    private RegionEvents() {
    }

    /** After every block, damage and drop guard. */
    public static void register(HouseManager houseManager, RegionServiceImpl regionService) {
        houses = houseManager;
        regions = regionService;
        GlobalEventHandler events = MinecraftServer.getGlobalEventHandler();

        events.addListener(PlayerBlockBreakEvent.class, ev -> {
            if (!BuildMode.isEditing(ev.getPlayer())) {
                fireBlock(ev, ev.getPlayer(), ev.getBlockPosition(), ev.getBlock().key().value(), OnBlockBreakTrigger.ID);
            }
        });
        events.addListener(PlayerBlockPlaceEvent.class, ev -> {
            if (!BuildMode.isEditing(ev.getPlayer())) {
                fireBlock(ev, ev.getPlayer(), ev.getBlockPosition(), ev.getBlock().key().value(), OnBlockPlaceTrigger.ID);
            }
        });
        events.addListener(PlayerBlockInteractEvent.class, ev -> {
            // The client sends one interact per hand; fire once.
            if (ev.getHand() == PlayerHand.MAIN && !BuildMode.isEditing(ev.getPlayer())) {
                fireBlock(ev, ev.getPlayer(), ev.getBlockPosition(), ev.getBlock().key().value(), OnInteractTrigger.ID);
            }
        });
        events.addListener(EntityDamageEvent.class, ev -> {
            if (!(ev.getEntity() instanceof Player victim)) {
                return;
            }
            Damage damage = ev.getDamage();
            fire(ev, victim, victim.getPosition(), PlayerDamageTrigger.ID, ctx -> {
                ctx.setVar("damage", RegionProperty.formatNumber(damage.getAmount()));
                ctx.setVar("cause", damage.getType().key().value());
                ctx.setVar("attacker", name(damage.getAttacker()));
                return ctx;
            });
        });
        events.addListener(PlayerDeathEvent.class, ev -> {
            Player player = ev.getPlayer();
            Damage last = player.getLastDamageSource();
            fire(null, player, player.getPosition(), PlayerDeathTrigger.ID, ctx -> {
                ctx.setVar("cause", last == null ? "" : last.getType().key().value());
                ctx.setVar("killer", last == null ? "" : name(last.getAttacker()));
                return ctx;
            });
        });
        events.addListener(ItemDropEvent.class, ev ->
                fireItem(ev, ev.getPlayer(), ev.getItemStack(), ItemDropTrigger.ID));
    }

    /** Before ItemPickup, which hands the item over: a later cancel would duplicate it. */
    public static void registerPickup(HouseManager houseManager, RegionServiceImpl regionService) {
        houses = houseManager;
        regions = regionService;
        MinecraftServer.getGlobalEventHandler().addListener(PickupItemEvent.class, ev -> {
            // A full inventory refuses the pickup every tick the player stands on it; that is not a pickup.
            if (ev.getLivingEntity() instanceof Player player && roomFor(player, ev.getItemStack())) {
                fireItem(ev, player, ev.getItemStack(), ItemPickupTrigger.ID);
            }
        });
    }

    private static boolean roomFor(Player player, ItemStack stack) {
        com.mythicmc.sandboxmc.plot.PlotContext context = com.mythicmc.sandboxmc.plot.Plots.context(player);
        if (context == null) {
            return false;
        }
        var inventory = context.inventory();
        for (int slot = 0; slot < inventory.getInnerSize(); slot++) {
            ItemStack inSlot = inventory.getItemStack(slot);
            if (inSlot.isAir() || (inSlot.isSimilar(stack) && inSlot.amount() < inSlot.maxStackSize())) {
                return true;
            }
        }
        return false;
    }

    private static void fireBlock(CancellableEvent ev, Player player, BlockVec pos, String block, String triggerId) {
        fire(ev, player, pos, triggerId, ctx -> {
            ctx.setVar("block", block);
            ctx.setVar("block_x", Integer.toString(pos.blockX()));
            ctx.setVar("block_y", Integer.toString(pos.blockY()));
            ctx.setVar("block_z", Integer.toString(pos.blockZ()));
            return ctx.withData("block", block).withData("block_pos", pos);
        });
    }

    private static void fireItem(CancellableEvent ev, Player player, ItemStack item, String triggerId) {
        fire(ev, player, player.getPosition(), triggerId, ctx -> {
            ctx.setVar("item", item.material().key().value());
            ctx.setVar("amount", Integer.toString(item.amount()));
            return ctx.withData("item", item);
        });
    }

    /** {@code ev} is null for an event that cannot be cancelled. */
    private static void fire(CancellableEvent ev, Player player, Point at, String triggerId,
                             UnaryOperator<ActionContext> vars) {
        if (houses == null || player == null || (ev != null && ev.isCancelled())) {
            return;
        }
        House house = houses.byInstance(player.getInstance());
        if (house == null) {
            return;
        }
        List<Region> stack = regions.stackAt(house, at);
        if (stack.isEmpty()) {
            return;
        }
        EventCancel cancel = ev == null ? null : new EventCancel(triggerId.replace('_', ' '));
        try {
            for (Region region : stack) {
                RegionRuntime.fire(player, house, region, triggerId, ctx -> {
                    ActionContext withVars = vars.apply(ctx);
                    return cancel == null ? withVars : withVars.withData(EventCancel.KEY, cancel);
                });
            }
        } finally {
            if (cancel != null) {
                cancel.close();
            }
        }
        if (cancel != null && cancel.cancelled()) {
            ev.setCancelled(true);
        }
    }

    private static String name(Entity entity) {
        if (entity == null) {
            return "";
        }
        return entity instanceof Player p ? p.getUsername() : entity.getEntityType().key().value();
    }
}
