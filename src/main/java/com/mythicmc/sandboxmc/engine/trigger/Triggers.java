package com.mythicmc.sandboxmc.engine.trigger;

import com.mythicmc.sandboxmc.engine.Engine;

public final class Triggers {

    public static void registerAll(Engine engine) {
        engine.registerTrigger(new OnInteractTrigger());
        engine.registerTrigger(new OnAttackTrigger());
        engine.registerTrigger(new ProximityEnterTrigger());
        engine.registerTrigger(new ProximityLeaveTrigger());
        engine.registerTrigger(new OnSpawnTrigger());
        engine.registerTrigger(new IntervalTrigger());
        engine.registerTrigger(new RegionEnterTrigger());
        engine.registerTrigger(new RegionLeaveTrigger());
        engine.registerTrigger(new RegionWalkTrigger());
        engine.registerTrigger(new ItemUseTrigger());
        engine.registerTrigger(new ItemLeftClickTrigger());
        engine.registerTrigger(new OnCommandTrigger());
        engine.registerTrigger(new OnBlockBreakTrigger());
        engine.registerTrigger(new OnBlockPlaceTrigger());
        engine.registerTrigger(new OnBlockPoweredTrigger());
        engine.registerTrigger(new OnArriveTrigger());
        engine.registerTrigger(new PlayerDamageTrigger());
        engine.registerTrigger(new PlayerDeathTrigger());
        engine.registerTrigger(new ItemDropTrigger());
        engine.registerTrigger(new ItemPickupTrigger());
    }

    private Triggers() {
    }
}
