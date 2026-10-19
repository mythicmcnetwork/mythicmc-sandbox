package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.BoardService;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;

import java.util.List;
import java.util.UUID;

final class BoardActions {

    private BoardActions() {
    }

    static ParamSpec scopeParam() {
        return ParamSpec.enom("scope", Strings.text("engine.action.board-actions.param.scope"), "player",
                List.of("player", "sandbox"));
    }

    static BoardService.Scope scope(JsonObject params) {
        return BoardService.Scope.of(Params.str(params, "scope", "player"));
    }

    static UUID playerId(ActionContext ctx) {
        Player player = ctx.player();
        return player == null ? null : player.getUuid();
    }

    static UUID instanceId(ActionContext ctx) {
        Instance instance = ctx.instance();
        return instance == null ? null : instance.getUuid();
    }

    /**
     * Expands only %var_x%, because a fire-scoped variable is gone by the time the sidebar draws; the rest
     * stays live. Null when the TextFilter blocks it.
     */
    static String text(ActionContext ctx, JsonObject params, String key) {
        return ctx.expandVarsShown(Params.str(params, key, ""));
    }
}
