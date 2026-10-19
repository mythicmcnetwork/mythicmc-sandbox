package com.mythicmc.sandboxmc;

import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.ParticleService;
import com.mythicmc.sandboxmc.engine.StatService;
import com.mythicmc.sandboxmc.engine.function.FunctionStore;
import com.mythicmc.sandboxmc.engine.preset.Presets;
import com.mythicmc.sandboxmc.engine.stat.StatStore;
import com.mythicmc.sandboxmc.gui.ComponentStore;
import com.mythicmc.sandboxmc.gui.GuiStore;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.item.ItemBehaviourStore;
import com.mythicmc.sandboxmc.npc.dialogue.DialogueStore;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.VisitorMode;
import com.mythicmc.sandboxmc.core.skin.Skins;
import com.mythicmc.sandboxmc.worldedit.BlueprintStore;
import com.mythicmc.sandboxmc.worldgen.DecorationStore;
import net.minestom.server.entity.Player;

import java.util.UUID;

/**
 * Static holder for the long-lived engine services, installed once by Main, so feature menus can expose a dependency-free {@code static openFor(Player)} that a hub tile wires as a plain {@code Consumer<Player>}. Read-only after {@link #install}.
 */
public final class SandboxServices {

    private static Engine engine;
    private static HouseManager houses;
    private static StatStore statStore;
    private static StatService stats;
    private static FunctionStore functionStore;
    private static DialogueStore dialogueStore;
    private static ParticleService particles;
    private static Skins skins;
    private static Presets presets;
    private static BlueprintStore blueprints;
    private static DecorationStore decorations;
    private static GuiStore guiStore;
    private static ComponentStore componentStore;
    private static ItemBehaviourStore itemBehaviours;
    private static com.mythicmc.sandboxmc.schedule.ScheduleStore schedules;
    private static com.mythicmc.sandboxmc.stars.StarService stars;
    private static com.mythicmc.sandboxmc.worldgen.WorldStore worlds;
    private static com.mythicmc.sandboxmc.blocktrigger.BlockTriggerStore blockTriggers;
    private static com.mythicmc.sandboxmc.cinematic.CinematicStore cinematics;
    private static com.mythicmc.sandboxmc.house.LastHouseStore lastHouses;

    private SandboxServices() {
    }

    /** Set on its own: built with the core stores, well before the engine install, and the sandbox picker needs it as soon as a menu can open. */
    public static void setLastHouses(com.mythicmc.sandboxmc.house.LastHouseStore store) {
        SandboxServices.lastHouses = store;
    }

    public static com.mythicmc.sandboxmc.house.LastHouseStore lastHouses() {
        return lastHouses;
    }

    public static void setCinematics(com.mythicmc.sandboxmc.cinematic.CinematicStore store) {
        SandboxServices.cinematics = store;
    }

    public static com.mythicmc.sandboxmc.cinematic.CinematicStore cinematics() {
        return cinematics;
    }

    public static void setBlockTriggers(com.mythicmc.sandboxmc.blocktrigger.BlockTriggerStore store) {
        SandboxServices.blockTriggers = store;
    }

    public static com.mythicmc.sandboxmc.blocktrigger.BlockTriggerStore blockTriggers() {
        return blockTriggers;
    }

    /**
     * Set on its own (not via {@link #install}): worlds load in Main before the engine install, and the tab header must tell a world from a house as soon as a player spawns.
     */
    public static void setWorlds(com.mythicmc.sandboxmc.worldgen.WorldStore worldStore) {
        SandboxServices.worlds = worldStore;
    }

    public static com.mythicmc.sandboxmc.worldgen.WorldStore worlds() {
        return worlds;
    }

    /**
     * Set on its own (not via {@link #install}): stars is built early in Main and menus need it as soon as a player can open one.
     */
    public static void setStars(com.mythicmc.sandboxmc.stars.StarService starService) {
        SandboxServices.stars = starService;
    }

    public static com.mythicmc.sandboxmc.stars.StarService stars() {
        return stars;
    }

    public static void install(Engine engine, HouseManager houses, StatStore statStore, StatService stats,
                               FunctionStore functionStore, DialogueStore dialogueStore,
                               ParticleService particles, Skins skins, Presets presets,
                               BlueprintStore blueprints, DecorationStore decorations,
                               GuiStore guiStore, ComponentStore componentStore,
                               ItemBehaviourStore itemBehaviours,
                               com.mythicmc.sandboxmc.schedule.ScheduleStore schedules) {
        SandboxServices.schedules = schedules;
        SandboxServices.engine = engine;
        SandboxServices.houses = houses;
        SandboxServices.statStore = statStore;
        SandboxServices.stats = stats;
        SandboxServices.functionStore = functionStore;
        SandboxServices.dialogueStore = dialogueStore;
        SandboxServices.particles = particles;
        SandboxServices.skins = skins;
        SandboxServices.presets = presets;
        SandboxServices.blueprints = blueprints;
        SandboxServices.decorations = decorations;
        SandboxServices.guiStore = guiStore;
        SandboxServices.componentStore = componentStore;
        SandboxServices.itemBehaviours = itemBehaviours;
    }

    public static Engine engine() {
        return engine;
    }

    public static HouseManager houses() {
        return houses;
    }

    public static StatStore statStore() {
        return statStore;
    }

    public static StatService stats() {
        return stats;
    }

    public static FunctionStore functionStore() {
        return functionStore;
    }

    public static com.mythicmc.sandboxmc.schedule.ScheduleStore schedules() {
        return schedules;
    }

    public static DialogueStore dialogueStore() {
        return dialogueStore;
    }

    public static ParticleService particles() {
        return particles;
    }

    public static Skins skins() {
        return skins;
    }

    public static Presets presets() {
        return presets;
    }

    public static BlueprintStore blueprints() {
        return blueprints;
    }

    public static DecorationStore decorations() {
        return decorations;
    }

    public static GuiStore guiStore() {
        return guiStore;
    }

    public static ComponentStore componentStore() {
        return componentStore;
    }

    public static ItemBehaviourStore itemBehaviours() {
        return itemBehaviours;
    }

    /**
     * The house the player may edit while standing in it, or null (guest, no house, not the owner). The single guard every editable entry point uses; staff in {@link AdminMode} count as owner of whichever house they are in.
     */
    public static House ownedHouse(Player player) {
        if (houses == null || player == null) {
            return null;
        }
        House house = houses.byInstance(player.getInstance());
        return canManage(player, house) ? house : null;
    }

    /**
     * The house the player stands in when they hold {@code capability} there, or null: the capability-aware sibling of {@link #ownedHouse}, opening for the owner, an admin, and members granted it, and refusing visitors (and managers previewing as visitor). Keep {@link #ownedHouse} for owner-only surfaces.
     */
    public static House editableHouse(Player player, Capability capability) {
        if (houses == null || player == null) {
            return null;
        }
        House house = houses.byInstance(player.getInstance());
        return house != null && Access.can(player, capability) ? house : null;
    }

    /**
     * Whether {@code player} may manage {@code house}: its owner, or staff in {@link AdminMode}. The shared predicate behind every owner-only gate.
     */
    public static boolean canManage(Player player, House house) {
        return player != null && canManage(player.getUuid(), house);
    }

    public static boolean canManage(UUID actor, House house) {
        // A player previewing as a visitor manages nothing, even their own plot (see VisitorMode).
        return house != null && actor != null && !VisitorMode.isActive(actor)
                && (actor.equals(house.owner()) || AdminMode.isActive(actor));
    }

    /**
     * Whether the player is the raw owner (or admin) of the house they stand in, ignoring the visitor-preview downgrade, so a menu can decide whether to offer the preview toggle.
     */
    public static boolean isHouseManager(Player player) {
        if (houses == null || player == null) {
            return false;
        }
        House house = houses.byInstance(player.getInstance());
        return house != null
                && (player.getUuid().equals(house.owner()) || AdminMode.isActive(player.getUuid()));
    }
}
