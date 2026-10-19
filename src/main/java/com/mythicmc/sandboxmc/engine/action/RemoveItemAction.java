package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.inventory.PlayerInventory;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;

public final class RemoveItemAction implements ActionType {

    @Override
    public String id() {
        return "remove_item";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.remove-item-action.name");
    }

    @Override
    public Material icon() {
        return Material.HOPPER;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(
                ParamSpec.material("material", Strings.text("engine.action.remove-item-action.param.material"),
                        "minecraft:diamond"),
                ParamSpec.intg("amount", Strings.text("engine.action.remove-item-action.param.amount"), 1));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return;
        }
        Material material = Material.fromKey(Params.str(params, "material", "minecraft:diamond"));
        if (material == null) {
            return;
        }
        int remaining = Math.max(0, Params.intg(params, "amount", 1));
        PlayerInventory inv = player.getInventory();
        for (int slot = 0; slot < inv.getSize() && remaining > 0; slot++) {
            ItemStack stack = inv.getItemStack(slot);
            if (stack == null || stack.isAir() || stack.material() != material) {
                continue;
            }
            int take = Math.min(remaining, stack.amount());
            remaining -= take;
            int left = stack.amount() - take;
            inv.setItemStack(slot, left <= 0 ? ItemStack.AIR : stack.withAmount(left));
        }
    }
}
