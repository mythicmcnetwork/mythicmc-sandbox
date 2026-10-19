package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.expr.ExprEval;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/** Transient, never written to disk. Read back as %var_name%. */
public final class SetVarAction implements ActionType {

    @Override
    public String id() {
        return "set_var";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.set-var-action.name");
    }

    @Override
    public Material icon() {
        return Material.NAME_TAG;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.str("name", Strings.text("engine.action.set-var-action.param.name"), ""),
                ParamSpec.expr("value", Strings.text("engine.action.set-var-action.param.value"), ""));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        String name = Params.str(params, "name", "").trim();
        if (name.isEmpty()) {
            return;
        }
        String value = ExprEval.string(Params.str(params, "value", ""), ctx::resolve);
        ctx.setVar(name, value);
    }
}
