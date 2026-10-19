package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

public final class RemoveScoreboardLineAction implements ActionType {

    @Override
    public String id() {
        return "remove_scoreboard_line";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.remove-scoreboard-line-action.name");
    }

    @Override
    public Material icon() {
        return Material.SHEARS;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                BoardActions.scopeParam(),
                ParamSpec.intg("line", Strings.text("engine.action.remove-scoreboard-line-action.param.line"), 1));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        ctx.board().removeLine(BoardActions.playerId(ctx), BoardActions.instanceId(ctx),
                BoardActions.scope(params), Params.intg(params, "line", 1));
    }
}
