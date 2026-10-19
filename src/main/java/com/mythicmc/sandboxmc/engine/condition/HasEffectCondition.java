package com.mythicmc.sandboxmc.engine.condition;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ConditionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;
import net.minestom.server.potion.PotionEffect;

import java.util.List;

public final class HasEffectCondition implements ConditionType {

    @Override
    public String id() {
        return "has_effect";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.condition.has-effect-condition.name");
    }

    @Override
    public Material icon() {
        return Material.SPLASH_POTION;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(ParamSpec.str("effect",
                Strings.text("engine.condition.has-effect-condition.param.effect"), "minecraft:speed"));
    }

    @Override
    public boolean test(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return false;
        }
        PotionEffect effect = PotionEffect.fromKey(Params.str(params, "effect", "minecraft:speed").trim());
        return effect != null && player.hasEffect(effect);
    }
}
