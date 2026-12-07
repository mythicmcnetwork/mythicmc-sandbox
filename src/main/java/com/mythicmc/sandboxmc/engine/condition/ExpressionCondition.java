package com.mythicmc.sandboxmc.engine.condition;

import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.expr.ExprEval;
import net.minestom.server.item.Material;

import java.util.List;

/** A blank expression is false. */
public final class ExpressionCondition extends Condition {

    public ExpressionCondition() {
        super("expression", "expression-condition.name", Material.REDSTONE,
                () -> List.of(ParamSpec.expr("expr", label("expression-condition.param.expr"), "1 == 1")), (ctx, p) -> {
                    String expr = Params.str(p, "expr", "");
                    return !expr.isBlank() && ExprEval.bool(expr, ctx::resolve);
                });
    }
}
