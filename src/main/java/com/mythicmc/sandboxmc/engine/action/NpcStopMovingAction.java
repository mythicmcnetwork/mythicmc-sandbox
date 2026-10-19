package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/** No-op, and allocates no pathfinder, for an NPC that was never moving. */
public final class NpcStopMovingAction implements ActionType {

    @Override
    public String id() {
        return "npc_stop_moving";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.npc-stop-moving-action.display-name");
    }

    @Override
    public Material icon() {
        return Material.BARRIER;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of();
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        if (ctx.data("npc") instanceof Npc npc) {
            npc.stopMoving();
        }
    }
}
