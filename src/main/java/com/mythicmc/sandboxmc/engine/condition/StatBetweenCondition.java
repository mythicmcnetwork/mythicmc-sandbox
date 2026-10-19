package com.mythicmc.sandboxmc.engine.condition;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ConditionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

public final class StatBetweenCondition implements ConditionType {

    @Override
    public String id() {
        return "stat_between";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.condition.stat-between-condition.name");
    }

    @Override
    public Material icon() {
        return Material.REPEATER;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.stat("key", Strings.text("engine.condition.stat-between-condition.param.key")),
                ParamSpec.dbl("min", Strings.text("engine.condition.stat-between-condition.param.min"), 0),
                ParamSpec.dbl("max", Strings.text("engine.condition.stat-between-condition.param.max"), 100),
                ParamSpec.bool("inclusive",
                        Strings.text("engine.condition.stat-between-condition.param.inclusive"), true));
    }

    @Override
    public boolean test(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return false;
        }
        String key = Params.str(params, "key", "");
        if (key.isBlank()) {
            return false;
        }
        double value = ctx.stats().getStat(ctx, key, 0);
        double min = Params.dbl(params, "min", 0);
        double max = Params.dbl(params, "max", 100);
        if (Params.bool(params, "inclusive", true)) {
            return value >= min && value <= max;
        }
        return value > min && value < max;
    }
}
