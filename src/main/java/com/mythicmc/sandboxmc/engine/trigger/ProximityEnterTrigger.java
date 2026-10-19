package com.mythicmc.sandboxmc.engine.trigger;

import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.TriggerType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/** Fires once on crossing in; must leave and return to fire again. range is in blocks. */
public final class ProximityEnterTrigger implements TriggerType {

    public static final String ID = "proximity_enter";
    public static final double DEFAULT_RANGE = 4;

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return Strings.text("engine.trigger.proximity-enter-trigger.display-name");
    }

    @Override
    public Material icon() {
        return Material.fromKey("minecraft:leather_boots");
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(ParamSpec.dbl("range", Strings.text("engine.trigger.proximity-enter-trigger.param.range"), DEFAULT_RANGE));
    }
}
