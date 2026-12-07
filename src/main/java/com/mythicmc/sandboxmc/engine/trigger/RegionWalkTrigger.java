package com.mythicmc.sandboxmc.engine.trigger;

/**
 * Fires on every block-step, so the heaviest region trigger: prefer region_enter/leave. Region name rides the
 * context as "region".
 */
public final class RegionWalkTrigger {

    public static final String ID = "region_walk";

    private RegionWalkTrigger() {
    }
}
