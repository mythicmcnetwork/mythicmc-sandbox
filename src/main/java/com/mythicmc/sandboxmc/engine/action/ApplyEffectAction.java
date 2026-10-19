package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;
import net.minestom.server.potion.Potion;
import net.minestom.server.potion.PotionEffect;

import java.util.List;

public final class ApplyEffectAction implements ActionType {

    @Override
    public String id() {
        return "apply_effect";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.apply-effect-action.display-name");
    }

    @Override
    public Material icon() {
        return Material.POTION;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.str("effect", Strings.text("engine.action.apply-effect-action.param.effect"), "minecraft:speed"),
                ParamSpec.intg("duration", Strings.text("engine.action.apply-effect-action.param.duration"), 200),
                ParamSpec.intg("amplifier", Strings.text("engine.action.apply-effect-action.param.amplifier"), 0));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return;
        }
        PotionEffect effect = PotionEffect.fromKey(Params.str(params, "effect", "minecraft:speed").trim());
        if (effect == null) {
            return;
        }
        int amplifier = Math.max(0, Params.intg(params, "amplifier", 0));
        int duration = Math.max(0, Params.intg(params, "duration", 200));
        player.addEffect(new Potion(effect, amplifier, duration));
    }
}
