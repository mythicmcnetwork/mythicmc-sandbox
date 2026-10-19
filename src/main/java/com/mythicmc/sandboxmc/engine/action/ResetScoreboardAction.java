package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * Player scope returns to the shared sandbox board; sandbox scope drops the shared board until its board
 * function runs for the next arrival.
 */
public final class ResetScoreboardAction implements ActionType {

    @Override
    public String id() {
        return "reset_scoreboard";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.reset-scoreboard-action.name");
    }

    @Override
    public Material icon() {
        return Material.RECOVERY_COMPASS;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(BoardActions.scopeParam());
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        ctx.board().reset(BoardActions.playerId(ctx), BoardActions.instanceId(ctx),
                BoardActions.scope(params));
    }
}
