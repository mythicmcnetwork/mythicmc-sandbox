package com.mythicmc.sandboxmc.engine.condition;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ConditionType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.Material;

public final class IsRainingCondition implements ConditionType {

    @Override
    public String id() {
        return "is_raining";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.condition.is-raining-condition.name");
    }

    @Override
    public Material icon() {
        return Material.WATER_BUCKET;
    }

    @Override
    public boolean test(ActionContext ctx, JsonObject params) {
        Instance instance = ctx.instance();
        return instance != null && instance.getWeather().isRaining();
    }
}
