package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;

public final class GiveItemAction implements ActionType {

    @Override
    public String id() {
        return "give_item";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.give-item-action.display-name");
    }

    @Override
    public Material icon() {
        return Material.CHEST;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.material("material", Strings.text("engine.action.give-item-action.param.material"),
                        "minecraft:diamond"),
                ParamSpec.intg("amount", Strings.text("engine.action.give-item-action.param.amount"), 1));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return;
        }
        Material material = Material.fromKey(Params.str(params, "material", "minecraft:stone"));
        if (material == null) {
            return;
        }
        int amount = Math.max(1, Params.intg(params, "amount", 1));
        player.getInventory().addItemStack(ItemStack.of(material, amount));
    }
}
