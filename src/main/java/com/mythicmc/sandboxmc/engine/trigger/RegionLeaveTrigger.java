package com.mythicmc.sandboxmc.engine.trigger;

import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.TriggerType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * Also fires on leaving the house or disconnecting; the player is the context player only if still
 * resolvable.
 */
public final class RegionLeaveTrigger implements TriggerType {

    public static final String ID = "region_leave";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return Strings.text("engine.trigger.region-leave-trigger.display-name");
    }

    @Override
    public Material icon() {
        return Material.IRON_DOOR;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of();
    }
}
