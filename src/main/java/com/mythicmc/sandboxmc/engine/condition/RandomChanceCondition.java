package com.mythicmc.sandboxmc.engine.condition;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ConditionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class RandomChanceCondition implements ConditionType {

    @Override
    public String id() {
        return "random_chance";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.condition.random-chance-condition.name");
    }

    @Override
    public Material icon() {
        return Material.RABBIT_FOOT;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(ParamSpec.dbl("percent",
                Strings.text("engine.condition.random-chance-condition.param.percent"), 50));
    }

    @Override
    public boolean test(ActionContext ctx, JsonObject params) {
        double percent = Params.dbl(params, "percent", 50);
        if (percent <= 0) {
            return false;
        }
        if (percent >= 100) {
            return true;
        }
        return ThreadLocalRandom.current().nextDouble(100.0) < percent;
    }
}
