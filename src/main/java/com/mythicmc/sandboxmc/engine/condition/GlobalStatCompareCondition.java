package com.mythicmc.sandboxmc.engine.condition;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ConditionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

public final class GlobalStatCompareCondition implements ConditionType {

    @Override
    public String id() {
        return "global_stat_compare";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.condition.global-stat-compare-condition.name");
    }

    @Override
    public Material icon() {
        return Material.REPEATER;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.stat("key", Strings.text("engine.condition.global-stat-compare-condition.param.key")),
                ParamSpec.enom("op", Strings.text("engine.condition.global-stat-compare-condition.param.op"),
                        ">=", CompareOp.SYMBOLS),
                ParamSpec.dbl("value", Strings.text("engine.condition.global-stat-compare-condition.param.value"), 0));
    }

    @Override
    public boolean test(ActionContext ctx, JsonObject params) {
        String key = Params.str(params, "key", "");
        if (key.isBlank()) {
            return false;
        }
        double current = ctx.stats().getGlobalStat(ctx, key, 0);
        return CompareOp.compare(current, Params.str(params, "op", ">="), Params.dbl(params, "value", 0));
    }
}
