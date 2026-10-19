package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.GameMode;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

public final class SetGamemodeAction implements ActionType {

    @Override
    public String id() {
        return "set_gamemode";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.set-gamemode-action.name");
    }

    @Override
    public Material icon() {
        return Material.DIAMOND_PICKAXE;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(ParamSpec.enom("mode", Strings.text("engine.action.set-gamemode-action.param.mode"),
                "SURVIVAL", List.of("SURVIVAL", "CREATIVE", "ADVENTURE", "SPECTATOR")));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return;
        }
        // Persists: only the trigger player or owner/trusted members, never a foreach
        // bystander.
        if (!ctx.mayAffectTargetPersistentState()) {
            return;
        }
        GameMode mode = GameMode.valueOf(Params.str(params, "mode", "SURVIVAL").toUpperCase());
        player.setGameMode(mode);
    }
}
