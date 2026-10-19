package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.sound.Tune;
import com.mythicmc.sandboxmc.sound.TuneActions;
import com.mythicmc.sandboxmc.sound.TunePlayer;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

/**
 * Declares no params: the tune is composed in the Sound Studio and inserted as a preset. Added directly it
 * carries an empty tune (no-op).
 */
public final class PlayTuneAction implements ActionType {

    @Override
    public String id() {
        return TuneActions.TYPE;
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.play-tune-action.name");
    }

    @Override
    public Material icon() {
        return Material.JUKEBOX;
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
