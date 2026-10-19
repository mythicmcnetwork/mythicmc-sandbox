package com.mythicmc.sandboxmc.permission;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.worldgen.SandboxWorld;
import com.mythicmc.sandboxmc.worldgen.WorldStore;
import net.minestom.server.entity.Player;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * The single authority for "may this player do X right now?", fusing who they are (admin / rank group) with where they stand (owner, member or visitor of this house) in {@link #can(Player, Capability)}.
 * Resolution order: admin mode ({@link AdminMode}) passes everything; in a shared world, only the owner builds and only WORLD_CAPABILITIES apply; then a group override for the capability node; then the capability's default policy for the player's {@link Relationship}.
 * Rank/group engine seam: teach {@link #groupResolver} to find a group, then {@link #set}/{@link #clear} overrides. Until then everyone is in {@link #DEFAULT_GROUP}. State is concurrent.
 */
public final class Access {

    public static final String DEFAULT_GROUP = "default";

    private static volatile HouseManager houses;
    private static final Map<String, Map<String, Boolean>> groupOverrides = new ConcurrentHashMap<>();
    private static volatile Function<Player, String> groupResolver = player -> DEFAULT_GROUP;
    private static final Set<Capability> WORLD_CAPABILITIES = EnumSet.of(
            Capability.BUILD, Capability.CHANGE_GAMEMODE, Capability.FLIGHT, Capability.CLEAR_INVENTORY);

    private Access() {
    }

    public static void init(HouseManager houseManager) {
        houses = houseManager;
    }

    public static boolean can(Player player, Capability capability) {
        if (player == null) {
            return false;
        }
        HouseManager manager = houses;
        House current = manager == null ? null : manager.byInstance(player.getInstance());
        if (current != null && !current.dataActive()) return false;
        // Admin passes everything, unless in visitor-preview mode, which acts as a guest and overrides even admin.
        if (AdminMode.isActive(player) && !VisitorMode.isActive(player)) {
            return true;
        }
        // Builds in a world go only through its diff store, so tools that write around it (worldedit, NPCs, decor) stay off.
        if (current == null) {
            SandboxWorld world = worldAt(player);
            if (world != null) {
                return WORLD_CAPABILITIES.contains(capability) && capability.allows(relationshipOf(player));
            }
        }
        Map<String, Boolean> group = groupOverrides.get(groupResolver.apply(player));
        if (group != null) {
            Boolean override = group.get(capability.node());
            if (override != null) {
                return override;
            }
        }
        Relationship relationship = relationshipOf(player);
        // A member may use exactly the grantable capabilities the owner delegated; non-grantable ones fall to the tier default.
        if (relationship == Relationship.TRUSTED && capability.grantable()) {
            HouseManager mgr = houses;
            House house = mgr == null ? null : mgr.byInstance(player.getInstance());
            return house != null && house.members().has(player.getUuid(), capability);
        }
        return capability.allows(relationship);
    }

    /**
     * The player's relationship to the house or world they stand in (OWNER, VISITOR, or NONE outside both). Admin mode is handled in {@link #can}.
     */
    public static Relationship relationshipOf(Player player) {
        HouseManager mgr = houses;
        if (mgr == null || player == null) {
            return Relationship.NONE;
        }
        House house = mgr.byInstance(player.getInstance());
        if (house == null) {
            SandboxWorld world = worldAt(player);
            if (world == null) {
                return Relationship.NONE;
            }
            return !VisitorMode.isActive(player) && WorldStore.isOwner(player, world.world())
                    ? Relationship.OWNER : Relationship.VISITOR;
        }
        // Visitor preview acts as a guest in their own plot (see VisitorMode).
        if (VisitorMode.isActive(player)) {
            return Relationship.VISITOR;
        }
        if (house.owner().equals(player.getUuid())) {
            return Relationship.OWNER;
        }
        return house.members().isMember(player.getUuid()) ? Relationship.TRUSTED : Relationship.VISITOR;
    }

    private static SandboxWorld worldAt(Player player) {
        WorldStore worlds = SandboxServices.worlds();
        return worlds == null ? null : worlds.byInstance(player.getInstance());
    }

    public static void groupResolver(Function<Player, String> resolver) {
        if (resolver != null) {
            groupResolver = resolver;
        }
    }

    public static void set(String group, Capability capability, boolean allowed) {
        groupOverrides.computeIfAbsent(group, g -> new ConcurrentHashMap<>())
                .put(capability.node(), allowed);
    }

    public static void clear(String group) {
        groupOverrides.remove(group);
    }
}
