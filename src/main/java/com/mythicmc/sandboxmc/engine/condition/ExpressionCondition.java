package com.mythicmc.sandboxmc.engine.condition;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ConditionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.expr.ExprEval;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/** A blank expression is false. */
public final class ExpressionCondition implements ConditionType {

    @Override
    public String id() {
        return "expression";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.condition.expression-condition.name");
    }

    @Override
    public Material icon() {
        return Material.REDSTONE;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(ParamSpec.expr("expr",
                Strings.text("engine.condition.expression-condition.param.expr"), "1 == 1"));
    }

    @Override
    public boolean test(ActionContext ctx, JsonObject params) {
        String expr = Params.str(params, "expr", "");
        if (expr.isBlank()) {
            return false;
        }
        return ExprEval.bool(expr, ctx::resolve);
    }
}
