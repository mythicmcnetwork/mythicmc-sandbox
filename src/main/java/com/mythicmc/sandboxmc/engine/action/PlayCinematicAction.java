package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * Sneaking skips it, and a player already in a cinematic is restored first, so two triggers can't stack.
 */
public final class PlayCinematicAction implements ActionType {

    @Override
    public String id() {
        return "play_cinematic";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.play-cinematic-action.display-name");
    }

    @Override
    public Material icon() {
        return Material.FILLED_MAP;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(ParamSpec.cinematic("cinematic", Strings.text("engine.action.play-cinematic-action.param.cinematic")));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null || ctx.house() == null) {
            return;
        }
        // A cinematic takes the camera off a player, so never run it on a foreach_player bystander.
        if (!ctx.mayAffectTargetPersistentState()) {
            return;
        }
        ctx.cinematics().play(player.getUuid(), ctx.house(), Params.str(params, "cinematic", ""));
    }
}
