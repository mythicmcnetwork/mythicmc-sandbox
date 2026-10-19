package com.mythicmc.sandboxmc.engine.condition;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ConditionType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

public final class IsOwnerCondition implements ConditionType {

    @Override
    public String id() {
        return "is_owner";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.condition.is-owner-condition.name");
    }

    @Override
    public Material icon() {
        return Material.PLAYER_HEAD;
    }

    @Override
    public boolean test(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return false;
        }
        return ctx.roles().isOwner(ctx.house(), player.getUuid());
    }
}
