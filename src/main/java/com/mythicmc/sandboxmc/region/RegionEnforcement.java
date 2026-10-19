package com.mythicmc.sandboxmc.region;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Point;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.damage.Damage;
import net.minestom.server.entity.damage.DamageType;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.entity.EntityDamageEvent;
import net.minestom.server.event.item.ItemDropEvent;
import net.minestom.server.event.item.PickupItemEvent;
import net.minestom.server.event.player.PlayerBlockBreakEvent;
import net.minestom.server.event.player.PlayerBlockInteractEvent;
import net.minestom.server.event.player.PlayerBlockPlaceEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.registry.RegistryKey;

/**
 * The passive half of region properties: listeners that cancel an action when the toggle in force there is Off, and
 * the damage multiplier. Building toggles never restrict a manager ({@link SandboxServices#canManage}). Fall damage is
 * decided by GameRuleService through {@link #toggleAt} so a region can turn it on over the sandbox rule. Flight,
 * gamemode, entry and physics are applied by {@link RegionRuntime}, as none is a cancellable event.
 */
public final class RegionEnforcement {

    private static HouseManager houses;
    private static RegionServiceImpl regions;

    private RegionEnforcement() {
    }

    public static void register(HouseManager houseManager, RegionServiceImpl regionService) {
        houses = houseManager;
        regions = regionService;
        GlobalEventHandler events = MinecraftServer.getGlobalEventHandler();

        events.addListener(PlayerBlockBreakEvent.class, ev -> {
            if (offForBuilder(ev.getPlayer(), ev.getInstance(), ev.getBlockPosition(), RegionProperty.BLOCK_BREAK)) {
                ev.setCancelled(true);
            }
        });
        events.addListener(PlayerBlockPlaceEvent.class, ev -> {
            if (offForBuilder(ev.getPlayer(), ev.getInstance(), ev.getBlockPosition(), RegionProperty.BLOCK_PLACE)) {
                ev.setCancelled(true);
            }
        });
        events.addListener(PlayerBlockInteractEvent.class, ev -> {
            if (offForBuilder(ev.getPlayer(), ev.getInstance(), ev.getBlockPosition(), RegionProperty.INTERACT)) {
                ev.setCancelled(true);
            }
        });
        events.addListener(ItemDropEvent.class, ev -> {
            if (off(ev.getInstance(), ev.getPlayer().getPosition(), RegionProperty.ITEM_DROP)) {
                ev.setCancelled(true);
            }
        });
        events.addListener(PickupItemEvent.class, ev -> {
            if (ev.getLivingEntity() instanceof Player p
                    && off(p.getInstance(), p.getPosition(), RegionProperty.ITEM_PICKUP)) {
                ev.setCancelled(true);
            }
        });
        events.addListener(EntityDamageEvent.class, ev -> {
            if (!(ev.getEntity() instanceof Player victim) || ev.isCancelled()) {
                return;
            }
            House house = houses.byInstance(victim.getInstance());
            if (house == null) {
                return;
            }
            if (damageOff(house, victim.getPosition(), ev.getDamage())) {
                ev.setCancelled(true);
                return;
            }
            String multiplier = regions.effective(house, victim.getPosition(), RegionProperty.DAMAGE_TAKEN);
            if (multiplier != null) {
                float scaled = ev.getDamage().getAmount() * Float.parseFloat(multiplier);
                if (scaled <= 0f) {
                    ev.setCancelled(true);
                } else {
                    ev.getDamage().setAmount(scaled);
                }
            }
        });
    }

    /** The toggle in force where the player stands at {@code point}: true on, false off, null Default. */
    public static Boolean toggleAt(Player player, Point point, RegionProperty property) {
        if (houses == null || regions == null || player == null) {
            return null;
        }
        House house = houses.byInstance(player.getInstance());
        return house == null ? null : regions.toggleAt(house, point, property);
    }

    /** Whether Visitor Mining is on here, so VisitGuard lets a guest break the block. */
    public static boolean visitorMayBreak(Player player, Point point) {
        if (houses == null || regions == null || player == null) {
            return false;
        }
        // A house whose data is no longer active (deleted) takes no writes, the same rule Access.can applies.
        House house = houses.byInstance(player.getInstance());
        return house != null && house.dataActive()
                && Boolean.TRUE.equals(regions.toggleAt(house, point, RegionProperty.VISITOR_MINING));
    }

    /**
     * Whether the region's Interact property refuses this player here. For listeners registered before this class,
     * which cannot rely on it having cancelled the event yet.
     */
    public static boolean interactOff(Player player, Instance instance, Point point) {
        return houses != null && regions != null && player != null
                && offForBuilder(player, instance, point, RegionProperty.INTERACT);
    }

    private static boolean offForBuilder(Player player, Instance instance, Point point, RegionProperty property) {
        House house = houses.byInstance(instance);
        if (house == null || SandboxServices.canManage(player, house)) {
            return false;
        }
        return Boolean.FALSE.equals(regions.toggleAt(house, point, property));
    }

    private static boolean off(Instance instance, Point point, RegionProperty property) {
        House house = houses.byInstance(instance);
        return house != null && Boolean.FALSE.equals(regions.toggleAt(house, point, property));
    }

    private static boolean damageOff(House house, Point at, Damage damage) {
        if (Boolean.FALSE.equals(regions.toggleAt(house, at, RegionProperty.DAMAGE))) {
            return true;
        }
        if (damage.getAttacker() instanceof Player
                && Boolean.FALSE.equals(regions.toggleAt(house, at, RegionProperty.PVP))) {
            return true;
        }
        RegionProperty typed = propertyForType(damage.getType());
        return typed != null && Boolean.FALSE.equals(regions.toggleAt(house, at, typed));
    }

    private static RegionProperty propertyForType(RegistryKey<DamageType> type) {
        if (type == null) {
            return null;
        }
        if (type.equals(DamageType.IN_FIRE) || type.equals(DamageType.ON_FIRE)
                || type.equals(DamageType.LAVA) || type.equals(DamageType.CAMPFIRE)) {
            return RegionProperty.FIRE_DAMAGE;
        }
        if (type.equals(DamageType.DROWN)) {
            return RegionProperty.DROWNING;
        }
        if (type.equals(DamageType.OUT_OF_WORLD)) {
            return RegionProperty.VOID_DAMAGE;
        }
        return null;
    }
}
