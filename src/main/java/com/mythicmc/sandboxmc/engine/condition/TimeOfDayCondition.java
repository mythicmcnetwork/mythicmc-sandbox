package com.mythicmc.sandboxmc.engine.condition;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ConditionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.Material;

import java.util.List;

/** Time of day is 0-23999 ticks: 0 sunrise, 6000 noon, 12000 sunset, 18000 midnight. */
public final class TimeOfDayCondition implements ConditionType {

    @Override
    public String id() {
        return "time_of_day";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.condition.time-of-day-condition.name");
    }

    @Override
    public Material icon() {
        return Material.CLOCK;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.enom("op", Strings.text("engine.condition.time-of-day-condition.param.op"),
                        ">=", CompareOp.SYMBOLS),
                ParamSpec.intg("ticks", Strings.text("engine.condition.time-of-day-condition.param.ticks"), 6000));
    }

    @Override
    public boolean test(ActionContext ctx, JsonObject params) {
        Instance instance = ctx.instance();
        if (instance == null) {
            return false;
        }
        long timeOfDay = Math.floorMod(instance.getTime(), 24000L);
        return CompareOp.compare(timeOfDay, Params.str(params, "op", ">="), Params.intg(params, "ticks", 6000));
    }
}
