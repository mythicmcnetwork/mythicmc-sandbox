package com.mythicmc.sandboxmc.engine.condition;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ConditionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;

/** Main hand only; has_item scans the whole inventory. */
public final class HoldingItemCondition implements ConditionType {

    @Override
    public String id() {
        return "holding_item";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.condition.holding-item-condition.name");
    }

    @Override
    public Material icon() {
        return Material.WOODEN_SWORD;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.material("material", Strings.text("engine.condition.holding-item-condition.param.material"),
                        "minecraft:diamond"),
                ParamSpec.intg("amount", Strings.text("engine.condition.holding-item-condition.param.amount"), 1));
    }

    @Override
    public boolean test(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return false;
        }
        Material material = Material.fromKey(Params.str(params, "material", "minecraft:diamond"));
        if (material == null) {
            return false;
        }
        ItemStack hand = player.getItemInMainHand();
        return hand != null && !hand.isAir() && hand.material() == material
                && hand.amount() >= Params.intg(params, "amount", 1);
    }
}
