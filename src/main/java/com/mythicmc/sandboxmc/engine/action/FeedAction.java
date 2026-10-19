package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

public final class FeedAction implements ActionType {

    @Override
    public String id() {
        return "feed";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.feed-action.display-name");
    }

    @Override
    public Material icon() {
        return Material.COOKED_BEEF;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(ParamSpec.intg("food", Strings.text("engine.action.feed-action.param.food"), 20));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return;
        }
        player.setFood(Math.max(0, Math.min(20, Params.intg(params, "food", 20))));
    }
}
