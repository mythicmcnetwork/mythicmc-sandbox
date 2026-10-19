package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

public final class OpenDialogueAction implements ActionType {

    @Override
    public String id() {
        return "open_dialogue";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.open-dialogue-action.display-name");
    }

    @Override
    public Material icon() {
        return Material.OAK_HANGING_SIGN;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(ParamSpec.dialogue("dialogue", Strings.text("engine.action.open-dialogue-action.param.dialogue")));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return;
        }
        String id = Params.str(params, "dialogue", "").trim();
        if (id.isEmpty()) {
            return;
        }
        ctx.dialogue().open(player, ctx.house(), id, ctx);
    }
}
