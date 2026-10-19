package com.mythicmc.sandboxmc.engine.condition;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ConditionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.Material;

import java.util.List;

public final class NearPlayerCondition implements ConditionType {

    @Override
    public String id() {
        return "near_player";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.condition.near-player-condition.name");
    }

    @Override
    public Material icon() {
        return Material.PLAYER_HEAD;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.dbl("range", Strings.text("engine.condition.near-player-condition.param.range"), 5),
                ParamSpec.intg("count", Strings.text("engine.condition.near-player-condition.param.count"), 1));
    }

    @Override
    public boolean test(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        Instance instance = ctx.instance();
        if (player == null || instance == null) {
            return false;
        }
        double range = Params.dbl(params, "range", 5);
        double rangeSq = range * range;
        int needed = Math.max(1, Params.intg(params, "count", 1));
        Pos origin = player.getPosition();
        int found = 0;
        for (Player other : instance.getPlayers()) {
            if (other == player) {
                continue;
            }
            if (other.getPosition().distanceSquared(origin) <= rangeSq) {
                found++;
                if (found >= needed) {
                    return true;
                }
            }
        }
        return false;
    }
}
