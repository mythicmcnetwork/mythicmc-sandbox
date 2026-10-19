package com.mythicmc.sandboxmc.session;

import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.house.PvpStyle;
import com.mythicmc.sandboxmc.region.RegionServiceImpl;
import io.github.togar2.pvp.MinestomPvP;
import io.github.togar2.pvp.feature.CombatFeatures;
import net.minestom.server.coordinate.Point;
import net.minestom.server.entity.Player;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.instance.AddEntityToInstanceEvent;
import net.minestom.server.event.player.PlayerDisconnectEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Minestom has no PvP, so this wires MinestomPvP: one modern-combat node on the global handler (it
 * also initialises each player's combat state on spawn, or the library's per-tick code NPEs), then
 * 1.8-vs-1.9+ is set per player with setLegacyAttack to match the house, modern outside houses.
 * Whether PvP damage is allowed is the region PVP flag. A region's pvpStyle overrides the house style;
 * it is resolved statelessly via RegionServiceImpl and RegionRuntime only pokes applyAt on region-edge
 * crossings.
 */
public final class PvpService {

    private static boolean registered = false;
    private static HouseManager houses;
    private static RegionServiceImpl regions;

    // Last legacy flag applied, so per-block-step re-applies are a no-op until it changes.
    private static final Map<UUID, Boolean> LAST = new ConcurrentHashMap<>();

    private PvpService() {
    }

    public static void setRegions(RegionServiceImpl regionService) {
        regions = regionService;
    }

    public static void register(GlobalEventHandler events, HouseManager houseManager) {
        if (registered) {
            return;
        }
        registered = true;
        houses = houseManager;
        MinestomPvP.init();

        // Attach once, globally; the per-player legacy toggle relies on the combat state it sets up.
        events.addChild(CombatFeatures.modernVanilla().createNode());

        // Reset the cache first so entering a new instance always re-applies.
        events.addListener(AddEntityToInstanceEvent.class, event -> {
            if (!(event.getEntity() instanceof Player player)) {
                return;
            }
            LAST.remove(player.getUuid());
            applyAt(player, houses.byInstance(event.getInstance()), player.getPosition());
        });
        events.addListener(PlayerDisconnectEvent.class, event -> LAST.remove(event.getPlayer().getUuid()));
    }

    /**
     * Scheduled next tick so the library has initialised the player's combat state before the toggle
     * lands.
     */
    public static void applyAt(Player player, House house, Point pos) {
        if (!registered || player == null) return;
        applyResolved(player, house, house != null && regions != null ? regions.pvpStyleOverride(house, pos) : null);
    }

    /** Reuses movement's already resolved override. */
    public static void applyResolved(Player player, House house, String override) {
        if (!registered || player == null) {
            return;
        }
        PvpStyle style = PvpStyle.fromId(override);
        if (style == null) style = house == null ? PvpStyle.MODERN : house.gameRules().pvpStyle();
        boolean legacy = style == PvpStyle.LEGACY;
        Boolean prev = LAST.get(player.getUuid());
        if (prev != null && prev == legacy) {
            return;
        }
        LAST.put(player.getUuid(), legacy);
        player.scheduler().scheduleNextTick(() -> MinestomPvP.setLegacyAttack(player, legacy));
    }

    public static void apply(House house) {
        for (Player player : house.instance().getPlayers()) {
            LAST.remove(player.getUuid());
            applyAt(player, house, player.getPosition());
        }
    }

}
