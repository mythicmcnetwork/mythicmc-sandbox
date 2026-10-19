package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

public final class ClearScoreboardAction implements ActionType {

    @Override
    public String id() {
        return "clear_scoreboard";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.clear-scoreboard-action.display-name");
    }

    @Override
    public Material icon() {
        return Material.SPONGE;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(BoardActions.scopeParam());
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        ctx.board().clear(BoardActions.playerId(ctx), BoardActions.instanceId(ctx),
                BoardActions.scope(params));
    }
}
