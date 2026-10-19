package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.NestedList;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.expr.ExprEval;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * The current iteration (0-based) is exposed as %var_index%. Capped at MAX_ITERATIONS; stop ends the loop
 * and the behaviour.
 */
public final class RepeatAction implements ActionType {

    public static final int MAX_ITERATIONS = 10_000;

    @Override
    public String id() {
        return "repeat";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.repeat-action.name");
    }

    @Override
    public Material icon() {
        return Material.CLOCK;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.expr("times", Strings.text("engine.action.repeat-action.param.times"), "3"),
                ParamSpec.actions("body", Strings.text("engine.action.repeat-action.param.body")));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        long times = (long) Math.floor(ExprEval.number(Params.str(params, "times", "0"), ctx::resolve));
        if (times <= 0) {
            return;
        }
        times = Math.min(times, MAX_ITERATIONS);
        List<ActionInstance> body = NestedList.readActions(params, "body");
        if (body.isEmpty()) {
            return;
        }
        for (long i = 0; i < times; i++) {
            ctx.setVar("index", Long.toString(i));
            ctx.engine().runNested(body, ctx);
        }
    }
}
