package com.mythicmc.sandboxmc.engine.condition;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ConditionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.Arrays;
import java.util.List;

public final class HasPermissionCondition implements ConditionType {

    private static final List<String> NODES =
            Arrays.stream(Capability.values()).map(Enum::name).toList();

    @Override
    public String id() {
        return "has_permission";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.condition.has-permission-condition.name");
    }

    @Override
    public Material icon() {
        return Material.IRON_DOOR;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(ParamSpec.enom("node", Strings.text("engine.condition.has-permission-condition.param.node"),
                NODES.isEmpty() ? "" : NODES.get(0), NODES));
    }

    @Override
    public boolean test(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return false;
        }
        String name = Params.str(params, "node", "");
        if (name.isBlank()) {
            return false;
        }
        Capability capability;
        try {
            capability = Capability.valueOf(name);
        } catch (IllegalArgumentException e) {
            return false;
        }
        return Access.can(player, capability);
    }
}
