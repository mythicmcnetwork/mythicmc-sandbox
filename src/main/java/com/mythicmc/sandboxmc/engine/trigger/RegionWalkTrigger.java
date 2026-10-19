package com.mythicmc.sandboxmc.engine.trigger;

import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.TriggerType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * Fires on every block-step, so the heaviest region trigger: prefer region_enter/leave. Region name rides
 * the context as "region".
 */
public final class RegionWalkTrigger implements TriggerType {

    public static final String ID = "region_walk";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return Strings.text("engine.trigger.region-walk-trigger.display-name");
    }

    @Override
    public Material icon() {
        return Material.LEATHER_BOOTS;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of();
    }
}
