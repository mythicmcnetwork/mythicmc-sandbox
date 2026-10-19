package com.mythicmc.sandboxmc.region;

import module java.base;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.Behaviour;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.trigger.RegionEnterTrigger;
import com.mythicmc.sandboxmc.engine.trigger.RegionLeaveTrigger;
import com.mythicmc.sandboxmc.engine.trigger.RegionWalkTrigger;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.session.PvpService;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.key.Key;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.GameMode;
import net.kyori.adventure.text.Component;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.attribute.Attribute;
import net.minestom.server.entity.attribute.AttributeModifier;
import net.minestom.server.entity.attribute.AttributeOperation;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.entity.EntityTeleportEvent;
import net.minestom.server.event.player.PlayerDisconnectEvent;
import net.minestom.server.event.player.PlayerMoveEvent;
import net.minestom.server.event.player.PlayerSpawnEvent;

/**
 * Owns the player-movement event sources that drive region triggers. On every block step it diffs the player's regions
 * against the previous step, applies the properties in force (gamemode, flight, combat style, physics), then fires
 * region_enter / region_leave / region_walk. Applying first means a behaviour that changes a property is not undone by
 * a stale view. Walking into a region whose Entry shuts the player out cancels the step. Per-player {@link State} is
 * keyed by uuid and dropped on disconnect. Wire after {@code WorldBoundsService.register()}.
 */
public final class RegionRuntime {

    private static Engine engine;
    private static HouseManager houses;
    private static RegionServiceImpl regions;

    private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();
    private static final long ENTRY_NOTICE_MS = 1000;
    private static final int MAX_REFRESH_DEPTH = 4;
    private static final ThreadLocal<int[]> REFRESH_DEPTH = ThreadLocal.withInitial(() -> new int[1]);

    /** The physics properties and the attribute each multiplies; the modifier id is per property. */
    private static final Map<RegionProperty, Attribute> PHYSICS = new EnumMap<>(Map.of(
            RegionProperty.WALK_SPEED, Attribute.MOVEMENT_SPEED,
            RegionProperty.JUMP_STRENGTH, Attribute.JUMP_STRENGTH,
            RegionProperty.GRAVITY, Attribute.GRAVITY,
            RegionProperty.SIZE, Attribute.SCALE));

    private RegionRuntime() {
    }

    private static final class State {
        House house;
        Set<String> regions = new HashSet<>();
        int bx, by, bz;
        boolean hasBlock;
        final Map<RegionProperty, Double> physics = new EnumMap<>(RegionProperty.class);
        long lastEntryNotice;
    }

    public static void init(Engine e, HouseManager h, RegionServiceImpl r) {
        engine = e;
        houses = h;
        regions = r;
    }

    public static void register() {
        GlobalEventHandler events = MinecraftServer.getGlobalEventHandler();
        events.addListener(PlayerMoveEvent.class, ev -> {
            if (entryRefused(ev.getPlayer(), ev.getNewPosition())) {
                ev.setCancelled(true);
                return;
            }
            onMove(ev.getPlayer(), ev.getNewPosition());
        });
        // Teleports (warp, /tp, engine teleport) may not raise PlayerMoveEvent, so recompute here too.
        events.addListener(EntityTeleportEvent.class, ev -> {
            if (ev.getEntity() instanceof Player p) {
                onMove(p, ev.getNewPosition());
            }
        });
        events.addListener(PlayerSpawnEvent.class, ev -> onMove(ev.getPlayer(), ev.getPlayer().getPosition()));
        events.addListener(PlayerDisconnectEvent.class, ev -> {
            Player player = ev.getPlayer();
            State st = STATES.remove(player.getUuid());
            if (st != null && st.house != null) {
                fireLeaveAll(player, st);
            }
        });
    }

    /**
     * Re-applies every player in the house after a property changed, firing enter/leave when Active flipped. Nested
     * refreshes from behaviours that change properties stop at {@link #MAX_REFRESH_DEPTH}.
     */
    public static void refresh(House house) {
        if (engine == null || house == null || house.instance() == null) {
            return;
        }
        int[] depth = REFRESH_DEPTH.get();
        if (depth[0] >= MAX_REFRESH_DEPTH) {
            throw new IllegalStateException("region properties kept changing each other in house " + house.owner()
                    + "#" + house.slot() + ", stopped after " + MAX_REFRESH_DEPTH + " rounds");
        }
        depth[0]++;
        try {
            for (Player player : house.instance().getPlayers()) {
                State st = STATES.get(player.getUuid());
                if (st != null && st.house == house) {
                    recompute(player, house, player.getPosition(), st);
                }
            }
        } finally {
            depth[0]--;
        }
    }

    private static boolean entryRefused(Player player, Pos to) {
        if (engine == null || player == null || to == null) {
            return false;
        }
        Pos from = player.getPosition();
        if (from.blockX() == to.blockX() && from.blockY() == to.blockY() && from.blockZ() == to.blockZ()) {
            return false;
        }
        House house = houses.byInstance(player.getInstance());
        if (house == null || SandboxServices.canManage(player, house)
                || mayEnter(player, house, to) || !mayEnter(player, house, from)) {
            return false;
        }
        State st = STATES.get(player.getUuid());
        long now = System.currentTimeMillis();
        if (st == null || now - st.lastEntryNotice >= ENTRY_NOTICE_MS) {
            if (st != null) {
                st.lastEntryNotice = now;
            }
            player.sendActionBar(MiniText.mm(Strings.text("region.entry.refused")));
        }
        return true;
    }

    private static boolean mayEnter(Player player, House house, Pos at) {
        String entry = regions.effective(house, at, RegionProperty.ENTRY);
        if (entry == null || entry.equals("everyone")) {
            return true;
        }
        return entry.equals("members") && house.members().isMember(player.getUuid());
    }

    private static void onMove(Player player, Pos pos) {
        if (engine == null || player == null || pos == null) {
            return;
        }
        House house = houses.byInstance(player.getInstance());
        State st = STATES.get(player.getUuid());

        if (house == null) {
            if (st != null) {
                if (st.house != null && !st.regions.isEmpty()) {
                    fireLeaveAll(player, st);
                }
                clearPhysics(player, st);
            }
            STATES.remove(player.getUuid());
            return;
        }

        int bx = pos.blockX(), by = pos.blockY(), bz = pos.blockZ();
        boolean sameHouse = st != null && st.house == house;
        if (sameHouse && st.hasBlock && st.bx == bx && st.by == by && st.bz == bz) {
            return;
        }

        if (st == null) {
            st = new State();
            STATES.put(player.getUuid(), st);
        }
        if (st.house != null && st.house != house && !st.regions.isEmpty()) {
            fireLeaveAll(player, st);
        }
        st.house = house;
        st.bx = bx;
        st.by = by;
        st.bz = bz;
        st.hasBlock = true;

        recompute(player, house, pos, st);
    }

    private static void recompute(Player player, House house, Pos pos, State st) {
        RegionServiceImpl.View view = regions.resolve(house, pos);
        Set<String> now = view.names();
        Set<String> prev = st.regions;
        st.regions = now;
        applyView(player, house, view, st);

        for (String name : prev) {
            if (!now.contains(name)) {
                Region r = house.regions().get(name);
                if (r != null) {
                    fire(player, house, r, RegionLeaveTrigger.ID);
                    sendMessage(player, house, r.value(RegionProperty.LEAVE_MESSAGE));
                }
            }
        }
        for (String name : now) {
            Region r = house.regions().get(name);
            if (r == null) {
                continue;
            }
            if (!prev.contains(name)) {
                fire(player, house, r, RegionEnterTrigger.ID);
                sendMessage(player, house, r.value(RegionProperty.ENTER_MESSAGE));
            }
            fire(player, house, r, RegionWalkTrigger.ID);
        }
    }

    private static void applyView(Player player, House house, RegionServiceImpl.View view, State st) {
        GameMode target = parseGamemode(view.value(RegionProperty.GAMEMODE), house.gameRules().defaultGamemode());
        // Owners/admins keep their own gamemode; only guests are forced to the region override or house default.
        // Mirrors GameRuleService.applyToPlayer.
        if (SandboxServices.canManage(player, house)) {
            target = player.getGameMode();
        } else if (player.getGameMode() != target) {
            player.setGameMode(target);
        }

        Boolean fly = view.toggle(RegionProperty.FLIGHT);
        boolean canFly = fly != null ? fly : Access.can(player, Capability.FLIGHT);
        if (target == GameMode.CREATIVE || target == GameMode.SPECTATOR) {
            canFly = true;
        }
        if (player.isAllowFlying() != canFly) {
            player.setAllowFlying(canFly);
            if (!canFly && player.isFlying()) {
                player.setFlying(false);
            }
        }

        PHYSICS.forEach((property, attribute) -> {
            Double multiplier = view.number(property);
            if (Objects.equals(multiplier, st.physics.get(property))) {
                return;
            }
            Key id = physicsKey(property);
            player.getAttribute(attribute).removeModifier(id);
            if (multiplier == null) {
                st.physics.remove(property);
            } else {
                st.physics.put(property, multiplier);
                player.getAttribute(attribute).addModifier(
                        new AttributeModifier(id, multiplier - 1, AttributeOperation.ADD_MULTIPLIED_TOTAL));
            }
        });

        PvpService.applyResolved(player, house, view.value(RegionProperty.COMBAT_STYLE));
    }

    private static void clearPhysics(Player player, State st) {
        st.physics.keySet().forEach(property ->
                player.getAttribute(PHYSICS.get(property)).removeModifier(physicsKey(property)));
        st.physics.clear();
    }

    private static Key physicsKey(RegionProperty property) {
        return Key.key("sandbox", "region_" + property.id());
    }

    private static GameMode parseGamemode(String name, GameMode fallback) {
        if (name == null || name.isBlank()) {
            return fallback;
        }
        try {
            return GameMode.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    private static void fireLeaveAll(Player player, State st) {
        Set<String> was = st.regions;
        st.regions = new HashSet<>();
        for (String name : was) {
            Region r = st.house.regions().get(name);
            if (r != null) {
                fire(player, st.house, r, RegionLeaveTrigger.ID);
                sendMessage(player, st.house, r.value(RegionProperty.LEAVE_MESSAGE));
            }
        }
    }

    static void fire(Player player, House house, Region region, String triggerId) {
        fire(player, house, region, triggerId, UnaryOperator.identity());
    }

    static void fire(Player player, House house, Region region, String triggerId, UnaryOperator<ActionContext> extra) {
        Engine e = engine;
        if (e == null) {
            return;
        }
        // Copy so a concurrent editor edit can't trip iteration.
        List<Behaviour> behaviours = new ArrayList<>(region.behaviours);
        for (Behaviour b : behaviours) {
            if (b == null || b.trigger == null || !triggerId.equals(b.trigger.typeId)) {
                continue;
            }
            ActionContext ctx = extra.apply(e.context(player, house.instance()).withData("region", region.name));
            if (e.testAll(b.conditions, ctx, b.match)) {
                e.run(b.onPass, ctx);
            } else {
                e.run(b.onFail, ctx);
            }
        }
    }

    private static void sendMessage(Player player, House house, String message) {
        if (player == null || message == null || message.isBlank()) {
            return;
        }
        Component line = engine.context(player, house.instance()).render(message);
        if (line != null) {
            player.sendMessage(line);
        }
    }
}
