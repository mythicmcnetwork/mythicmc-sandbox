package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/** A line past the end pads the gap with blanks, so a function can set lines in any order. */
public final class SetScoreboardLineAction implements ActionType {

    @Override
    public String id() {
        return "set_scoreboard_line";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.set-scoreboard-line-action.name");
    }

    @Override
    public Material icon() {
        return Material.DARK_OAK_SIGN;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                BoardActions.scopeParam(),
                ParamSpec.intg("line", Strings.text("engine.action.set-scoreboard-line-action.param.line"), 1),
                ParamSpec.text("text", Strings.text("engine.action.set-scoreboard-line-action.param.text"), ""));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        String text = BoardActions.text(ctx, params, "text");
        if (text == null) {
            return;
        }
        ctx.board().setLine(BoardActions.playerId(ctx), BoardActions.instanceId(ctx),
                BoardActions.scope(params), Params.intg(params, "line", 1), text);
    }
}
