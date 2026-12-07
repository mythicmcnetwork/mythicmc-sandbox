package com.mythicmc.sandboxmc.engine.action;

import com.mythicmc.sandboxmc.engine.MatchMode;
import com.mythicmc.sandboxmc.engine.NestedList;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * Real nesting, unlike a behaviour's single onPass/onFail. The condition list's match mode is stored under
 * conditions_match.
 */
public final class IfAction extends Action {

    public IfAction() {
        super("if", "if-action.display-name", Material.OAK_SIGN, () -> List.of(
                ParamSpec.conditions("conditions", label("if-action.param.conditions")),
                ParamSpec.actions("then", label("if-action.param.then")),
                ParamSpec.actions("else", label("if-action.param.else"))), (ctx, p) -> {
            MatchMode mode = MatchMode.of(Params.str(p, "conditions_match", "ALL"));
            boolean passed = ctx.engine().testAll(NestedList.readConditions(p, "conditions"), ctx, mode);
            ctx.engine().runNested(NestedList.readActions(p, passed ? "then" : "else"), ctx);
        });
    }
}
