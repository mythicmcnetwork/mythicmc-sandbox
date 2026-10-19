package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.expr.ExprEval;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

public final class SetStatAction implements ActionType {

    @Override
    public String id() {
        return "set_stat";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.set-stat-action.name");
    }

    @Override
    public Material icon() {
        return Material.REDSTONE;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.stat("key", Strings.text("engine.action.set-stat-action.param.key")),
                ParamSpec.expr("value", Strings.text("engine.action.set-stat-action.param.value"), "0"));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return;
        }
        String key = Params.str(params, "key", "").trim();
        if (key.isEmpty()) {
            return;
        }
        ctx.stats().setStat(ctx, key, ExprEval.number(Params.str(params, "value", "0"), ctx::resolve));
    }
}
