package com.mythicmc.sandboxmc.engine.action;

import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.engine.expr.ExprEval;
import net.minestom.server.item.Material;

import java.util.List;

/** Transient, never written to disk. Read back as %var_name%. */
public final class SetVarAction extends Action {

    public SetVarAction() {
        super("set_var", "set-var-action.name", Material.NAME_TAG, () -> List.of(
                ParamSpec.str("name", label("set-var-action.param.name"), ""),
                ParamSpec.expr("value", label("set-var-action.param.value"), "")), (ctx, p) -> {
            String name = Params.str(p, "name", "").trim();
            if (!name.isEmpty()) {
                ctx.setVar(name, ExprEval.string(Params.str(p, "value", ""), ctx::resolve));
            }
        });
    }
}
