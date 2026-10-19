package com.mythicmc.sandboxmc.engine.condition;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ConditionType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.Material;

public final class WorldIsDayCondition implements ConditionType {

    private static final long NIGHT_START = 13000L;

    @Override
    public String id() {
        return "world_is_day";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.condition.world-is-day-condition.name");
    }

    @Override
    public Material icon() {
        return Material.DAYLIGHT_DETECTOR;
    }

    @Override
    public boolean test(ActionContext ctx, JsonObject params) {
        Instance instance = ctx.instance();
        if (instance == null) {
            return false;
        }
        return Math.floorMod(instance.getTime(), 24000L) < NIGHT_START;
    }
}
