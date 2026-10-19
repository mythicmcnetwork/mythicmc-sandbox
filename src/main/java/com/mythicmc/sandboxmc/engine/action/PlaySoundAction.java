package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.sound.Tune;
import com.mythicmc.sandboxmc.sound.TuneActions;
import com.mythicmc.sandboxmc.sound.TunePlayer;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

/** Legacy single-sound saves (top-level sound/volume/pitch) still play as a one-note tune. */
public final class PlaySoundAction implements ActionType {

    @Override
    public String id() {
        return "play_sound";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.play-sound-action.name");
    }

    @Override
    public Material icon() {
        return Material.NOTE_BLOCK;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(ParamSpec.sound("sound", Strings.text("engine.action.play-sound-action.param.sound")));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return;
        }
        Tune tune = TuneActions.fromParams(params);
        TunePlayer.play(player, tune);
    }
}
