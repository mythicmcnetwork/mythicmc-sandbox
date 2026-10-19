package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

/** forward pushes along the look direction, up adds lift; inputs are scaled by STRENGTH. */
public final class LaunchAction implements ActionType {

    private static final double STRENGTH = 20.0;

    @Override
    public String id() {
        return "launch";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.launch-action.display-name");
    }

    @Override
    public Material icon() {
        return Material.FIREWORK_ROCKET;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.dbl("forward", Strings.text("engine.action.launch-action.param.forward"), 0),
                ParamSpec.dbl("up", Strings.text("engine.action.launch-action.param.up"), 1.0));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return;
        }
        double forward = Params.dbl(params, "forward", 0);
        double up = Params.dbl(params, "up", 1.0);
        Vec look = player.getPosition().direction();
        Vec velocity = look.mul(forward * STRENGTH).withY(y -> y + up * STRENGTH);
        player.setVelocity(velocity);
    }
}
