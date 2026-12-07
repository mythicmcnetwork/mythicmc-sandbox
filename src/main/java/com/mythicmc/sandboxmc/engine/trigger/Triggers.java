package com.mythicmc.sandboxmc.engine.trigger;

import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.TriggerType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * Every built-in trigger, in the order the trigger picker lists them. The ids other packages fire live in the
 * one-constant classes next to this; the NPC-only ids below are fired by BehaviourRuntime.
 */
public final class Triggers {

    /** The NPC takes no damage; this is purely a hit signal. The attacker is the context player. */
    static final String ON_ATTACK = "on_attack";
    /** Fires once on crossing in; must leave and return to fire again. range is in blocks. */
    static final String PROXIMITY_ENTER = "proximity_enter";
    /** Also fires when the player leaves the instance entirely. range is in blocks. */
    static final String PROXIMITY_LEAVE = "proximity_leave";
    static final double DEFAULT_RANGE = 4;
    /** No acting player: the context player is null. */
    static final String ON_SPAWN = "on_spawn";
    /** Fires every `ticks` server ticks (20 = 1 second) while the NPC is loaded. The context player is null. */
    static final String INTERVAL = "interval";
    static final long DEFAULT_TICKS = 100;
    /** Floor enforced at fire time, so ticks=1 can't run every tick. */
    static final long MIN_TICKS = 10;
    /** An npc_walk_to reaching its destination or an npc_patrol touching a waypoint; not wander or follow. No player. */
    static final String ON_ARRIVE = "on_arrive";

    private Triggers() {
    }

    public static void registerAll(Engine engine) {
        List.of(
                new TriggerType(OnInteractTrigger.ID, "on-interact-trigger.display-name", Material.TRIPWIRE_HOOK),
                new TriggerType(ON_ATTACK, "on-attack-trigger.display-name", Material.IRON_SWORD),
                new TriggerType(PROXIMITY_ENTER, "proximity-enter-trigger.display-name", Material.LEATHER_BOOTS,
                        () -> List.of(range("proximity-enter-trigger"))),
                new TriggerType(PROXIMITY_LEAVE, "proximity-leave-trigger.display-name", Material.IRON_BOOTS,
                        () -> List.of(range("proximity-leave-trigger"))),
                new TriggerType(ON_SPAWN, "on-spawn-trigger.display-name", Material.FIREWORK_ROCKET),
                new TriggerType(INTERVAL, "interval-trigger.display-name", Material.CLOCK, () -> List.of(
                        ParamSpec.intg("ticks", Strings.text("engine.trigger.interval-trigger.param.ticks"), DEFAULT_TICKS))),
                new TriggerType(RegionEnterTrigger.ID, "region-enter-trigger.display-name", Material.OAK_DOOR),
                new TriggerType(RegionLeaveTrigger.ID, "region-leave-trigger.display-name", Material.IRON_DOOR),
                new TriggerType(RegionWalkTrigger.ID, "region-walk-trigger.display-name", Material.LEATHER_BOOTS),
                new TriggerType(ItemUseTrigger.ID, "item-use-trigger.display-name", Material.CARROT_ON_A_STICK),
                new TriggerType(ItemLeftClickTrigger.ID, "item-left-click-trigger.display-name", Material.WOODEN_SWORD),
                new TriggerType(OnCommandTrigger.ID, "on-command-trigger.display-name", Material.COMMAND_BLOCK),
                new TriggerType(OnBlockBreakTrigger.ID, "on-block-break-trigger.display-name", Material.DIAMOND_PICKAXE),
                new TriggerType(OnBlockPlaceTrigger.ID, "on-block-place-trigger.display-name", Material.GRASS_BLOCK),
                new TriggerType(OnBlockPoweredTrigger.ID, "on-block-powered-trigger.display-name", Material.LEVER),
                new TriggerType(ON_ARRIVE, "on-arrive-trigger.display-name", Material.TARGET),
                new TriggerType(PlayerDamageTrigger.ID, "player-damage-trigger.display-name", Material.IRON_CHESTPLATE),
                new TriggerType(PlayerDeathTrigger.ID, "player-death-trigger.display-name", Material.SKELETON_SKULL),
                new TriggerType(ItemDropTrigger.ID, "item-drop-trigger.display-name", Material.DROPPER),
                new TriggerType(ItemPickupTrigger.ID, "item-pickup-trigger.display-name", Material.HOPPER)
        ).forEach(engine::registerTrigger);
    }

    private static ParamSpec range(String trigger) {
        return ParamSpec.dbl("range", Strings.text("engine.trigger." + trigger + ".param.range"), DEFAULT_RANGE);
    }
}
