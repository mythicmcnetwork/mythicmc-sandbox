package com.mythicmc.sandboxmc.engine.condition;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ConditionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

public final class InRegionCondition implements ConditionType {

    @Override
    public String id() {
        return "in_region";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.condition.in-region-condition.name");
    }

    @Override
    public Material icon() {
        return Material.FILLED_MAP;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(ParamSpec.str("region",
                Strings.text("engine.condition.in-region-condition.param.region"), ""));
    }

    @Override
    public boolean test(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return false;
        }
        String region = Params.str(params, "region", "");
        if (region.isBlank()) {
            return false;
        }
        return ctx.regions().inRegion(ctx.house(), player.getPosition(), region);
    }
}
