package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

public final class ClearInventoryAction implements ActionType {

    @Override
    public String id() {
        return "clear_inventory";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.clear-inventory-action.display-name");
    }

    @Override
    public Material icon() {
        return Material.BUCKET;
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return;
        }
        // Persists: only the trigger player or owner/trusted members, never a foreach
        // bystander.
        if (!ctx.mayAffectTargetPersistentState()) {
            return;
        }
        player.getInventory().clear();
    }
}
