package com.mythicmc.sandboxmc.engine.trigger;

import com.mythicmc.sandboxmc.engine.TriggerType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

/**
 * Fires when an npc_walk_to reaches its destination or an npc_patrol touches a waypoint. Not for wander or
 * follow. No acting player.
 */
public final class OnArriveTrigger implements TriggerType {

    public static final String ID = "on_arrive";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return Strings.text("engine.trigger.on-arrive-trigger.display-name");
    }

    @Override
    public Material icon() {
        return Material.fromKey("minecraft:target");
    }
}
