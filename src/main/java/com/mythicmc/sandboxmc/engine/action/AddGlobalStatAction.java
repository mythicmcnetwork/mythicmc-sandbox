package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.expr.ExprEval;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

public final class AddGlobalStatAction implements ActionType {

    @Override
    public String id() {
        return "add_global_stat";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.add-global-stat-action.display-name");
    }

    @Override
    public Material icon() {
        return Material.COMPARATOR;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.stat("key", Strings.text("engine.action.add-global-stat-action.param.key")),
                ParamSpec.expr("amount", Strings.text("engine.action.add-global-stat-action.param.amount"), "1"));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        String key = Params.str(params, "key", "").trim();
        if (key.isEmpty()) {
            return;
        }
        ctx.stats().addGlobalStat(ctx, key, ExprEval.number(Params.str(params, "amount", "1"), ctx::resolve));
    }
}
