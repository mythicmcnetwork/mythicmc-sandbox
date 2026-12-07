package com.mythicmc.sandboxmc.engine.action;

import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.NestedList;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.expr.ExprEval;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * The current iteration (0-based) is exposed as %var_index%. Capped at MAX_ITERATIONS; stop ends the loop
 * and the behaviour.
 */
public final class RepeatAction extends Action {

    private static final int MAX_ITERATIONS = 10_000;

    public RepeatAction() {
        super("repeat", "repeat-action.name", Material.CLOCK, () -> List.of(
                ParamSpec.expr("times", label("repeat-action.param.times"), "3"),
                ParamSpec.actions("body", label("repeat-action.param.body"))), (ctx, p) -> {
            long times = Math.min(MAX_ITERATIONS, (long) Math.floor(ExprEval.number(Params.str(p, "times", "0"), ctx::resolve)));
            List<ActionInstance> body = times > 0 ? NestedList.readActions(p, "body") : List.of();
            for (long i = 0; i < times && !body.isEmpty(); i++) {
                ctx.setVar("index", Long.toString(i));
                ctx.engine().runNested(body, ctx);
            }
        });
    }
}
