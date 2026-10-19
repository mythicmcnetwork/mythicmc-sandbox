package com.mythicmc.sandboxmc.engine.condition;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ConditionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

public final class HealthAtLeastCondition implements ConditionType {

    @Override
    public String id() {
        return "health_at_least";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.condition.health-at-least-condition.name");
    }

    @Override
    public Material icon() {
        return Material.GOLDEN_APPLE;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(ParamSpec.dbl("health",
                Strings.text("engine.condition.health-at-least-condition.param.health"), 20));
    }

    @Override
    public boolean test(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return false;
        }
        return player.getHealth() >= Params.dbl(params, "health", 20);
    }
}
