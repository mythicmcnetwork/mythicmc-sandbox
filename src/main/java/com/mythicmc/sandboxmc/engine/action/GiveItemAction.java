package com.mythicmc.sandboxmc.engine.action;

import com.mythicmc.sandboxmc.engine.ParamSpec;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;

public final class GiveItemAction extends Action {

    public GiveItemAction() {
        super("give_item", "give-item-action.display-name", Material.CHEST, () -> List.of(
                ParamSpec.material("material", label("give-item-action.param.material"), "minecraft:diamond"),
                ParamSpec.intg("amount", label("give-item-action.param.amount"), 1)), player((ctx, player, p) -> {
            Material material = Material.fromKey(Params.str(p, "material", "minecraft:stone"));
            if (material != null) {
                player.getInventory().addItemStack(ItemStack.of(material, Math.max(1, Params.intg(p, "amount", 1))));
            }
        }));
    }
}
