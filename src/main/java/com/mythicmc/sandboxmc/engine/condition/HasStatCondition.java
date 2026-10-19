package com.mythicmc.sandboxmc.engine.condition;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ConditionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * Reads the stat with a NaN sentinel default: an absent key returns it, any stored value (even 0) does not.
 */
public final class HasStatCondition implements ConditionType {

    @Override
    public String id() {
        return "has_stat";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.condition.has-stat-condition.name");
    }

    @Override
    public Material icon() {
        return Material.NAME_TAG;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(ParamSpec.stat("key", Strings.text("engine.condition.has-stat-condition.param.key")));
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
        double value = ctx.stats().getStat(ctx, key, Double.NaN);
        return !Double.isNaN(value);
    }
}
