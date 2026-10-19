package com.mythicmc.sandboxmc.engine.condition;

import com.mythicmc.sandboxmc.engine.Engine;

public final class Conditions {

    private Conditions() {
    }

    public static void registerAll(Engine engine) {
        engine.registerCondition(new ExpressionCondition());
        engine.registerCondition(new StatCompareCondition());
        engine.registerCondition(new GlobalStatCompareCondition());
        engine.registerCondition(new PlaceholderCompareCondition());
        engine.registerCondition(new HasPermissionCondition());
        engine.registerCondition(new IsOwnerCondition());
        engine.registerCondition(new InGamemodeCondition());
        engine.registerCondition(new IsSneakingCondition());
        engine.registerCondition(new HealthAtLeastCondition());
        engine.registerCondition(new FoodAtLeastCondition());
        engine.registerCondition(new InRegionCondition());
        engine.registerCondition(new RegionPropertyCondition());
        engine.registerCondition(new RandomChanceCondition());
        engine.registerCondition(new TimeOfDayCondition());
        engine.registerCondition(new WorldIsDayCondition());
        engine.registerCondition(new HasItemCondition());
        engine.registerCondition(new StatBetweenCondition());
        engine.registerCondition(new HasStatCondition());
        engine.registerCondition(new HoldingItemCondition());
        engine.registerCondition(new NearPlayerCondition());
        engine.registerCondition(new IsRainingCondition());
        engine.registerCondition(new HasEffectCondition());
        engine.registerCondition(new InDialogueCondition());
    }
}
