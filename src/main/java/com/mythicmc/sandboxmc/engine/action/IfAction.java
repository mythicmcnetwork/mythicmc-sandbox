package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ConditionInstance;
import com.mythicmc.sandboxmc.engine.MatchMode;
import com.mythicmc.sandboxmc.engine.NestedList;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * Real nesting, unlike a behaviour's single onPass/onFail. The condition list's match mode is stored under
 * conditions_match.
 */
public final class IfAction implements ActionType {

    @Override
    public String id() {
        return "if";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.if-action.display-name");
    }

    @Override
    public Material icon() {
        return Material.OAK_SIGN;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.conditions("conditions", Strings.text("engine.action.if-action.param.conditions")),
                ParamSpec.actions("then", Strings.text("engine.action.if-action.param.then")),
                ParamSpec.actions("else", Strings.text("engine.action.if-action.param.else")));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        List<ConditionInstance> conditions = NestedList.readConditions(params, "conditions");
        MatchMode mode = "ANY".equalsIgnoreCase(Params.str(params, "conditions_match", "ALL"))
                ? MatchMode.ANY : MatchMode.ALL;
        boolean passed = ctx.engine().testAll(conditions, ctx, mode);
        List<ActionInstance> branch = NestedList.readActions(params, passed ? "then" : "else");
        ctx.engine().runNested(branch, ctx);
    }
}
