package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/** Hiding keeps the contents, so showing it again brings the same board back. */
public final class ShowScoreboardAction implements ActionType {

    @Override
    public String id() {
        return "show_scoreboard";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.show-scoreboard-action.name");
    }

    @Override
    public Material icon() {
        return Material.SPYGLASS;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                BoardActions.scopeParam(),
                ParamSpec.bool("shown", Strings.text("engine.action.show-scoreboard-action.param.shown"), true));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        ctx.board().setVisible(BoardActions.playerId(ctx), BoardActions.instanceId(ctx),
                BoardActions.scope(params), Params.bool(params, "shown", true));
    }
}
