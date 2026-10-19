package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/** Colour codes and placeholders stay raw and resolve per viewer. */
public final class SetScoreboardTitleAction implements ActionType {

    @Override
    public String id() {
        return "set_scoreboard_title";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.set-scoreboard-title-action.name");
    }

    @Override
    public Material icon() {
        return Material.WRITTEN_BOOK;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                BoardActions.scopeParam(),
                ParamSpec.text("title", Strings.text("engine.action.set-scoreboard-title-action.param.title"), ""));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        String title = BoardActions.text(ctx, params, "title");
        if (title == null) {
            return;
        }
        ctx.board().setTitle(BoardActions.playerId(ctx), BoardActions.instanceId(ctx),
                BoardActions.scope(params), title);
    }
}
