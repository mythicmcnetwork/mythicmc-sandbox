package com.mythicmc.sandboxmc.engine.condition;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ConditionType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

public final class InDialogueCondition implements ConditionType {

    @Override
    public String id() {
        return "in_dialogue";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.condition.in-dialogue-condition.name");
    }

    @Override
    public Material icon() {
        return Material.OAK_HANGING_SIGN;
    }

    @Override
    public boolean test(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        return player != null && ctx.dialogue().isOpen(player);
    }
}
