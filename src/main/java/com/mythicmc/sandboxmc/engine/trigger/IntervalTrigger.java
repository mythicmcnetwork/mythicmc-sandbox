package com.mythicmc.sandboxmc.engine.trigger;

import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.TriggerType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/** Fires every `ticks` server ticks (20 = 1 second) while the NPC is loaded. The context player is null. */
public final class IntervalTrigger implements TriggerType {

    public static final String ID = "interval";
    public static final long DEFAULT_TICKS = 100;
    /** Floor enforced at fire time, so ticks=1 can't run every tick. */
    public static final long MIN_TICKS = 10;

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayName() {
        return Strings.text("engine.trigger.interval-trigger.display-name");
    }

    @Override
    public Material icon() {
        return Material.fromKey("minecraft:clock");
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(ParamSpec.intg("ticks", Strings.text("engine.trigger.interval-trigger.param.ticks"), DEFAULT_TICKS));
    }
}
