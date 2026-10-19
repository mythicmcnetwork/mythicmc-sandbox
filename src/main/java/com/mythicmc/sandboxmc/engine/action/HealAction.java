package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.attribute.Attribute;
import net.minestom.server.item.Material;

import java.util.List;

/** amount -1 (default) heals to full; positive adds half-hearts, capped at max health. */
public final class HealAction implements ActionType {

    @Override
    public String id() {
        return "heal";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.heal-action.display-name");
    }

    @Override
    public Material icon() {
        return Material.GOLDEN_APPLE;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(ParamSpec.dbl("amount", Strings.text("engine.action.heal-action.param.amount"), -1));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return;
        }
        float max = (float) player.getAttributeValue(Attribute.MAX_HEALTH);
        double amount = Params.dbl(params, "amount", -1);
        if (amount < 0) {
            player.setHealth(max);
            return;
        }
        player.setHealth((float) Math.min(player.getHealth() + amount, max));
    }
}
