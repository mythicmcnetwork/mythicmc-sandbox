package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.particle.ParticleSpec;
import com.mythicmc.sandboxmc.particle.ParticleSpecActions;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.UUID;

/**
 * Stored inline so the trail never depends on a catalog lookup. A legacy effect-only save still resolves
 * through the catalog.
 */
public final class SetTrailAction implements ActionType {

    @Override
    public String id() {
        return "set_trail";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.set-trail-action.name");
    }

    @Override
    public Material icon() {
        return Material.LEAD;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of(ParamSpec.particle("particle", Strings.text("engine.action.set-trail-action.param.particle")));
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        Player player = ctx.player();
        if (player == null) {
            return;
        }
        // The trail is scoped to this house world and never follows the player into another one.
        ParticleSpec spec = ParticleSpecActions.fromParams(params);
        Instance instance = ctx.instance();
        UUID scope = instance == null ? null : instance.getUuid();
        ctx.particles().setTrailSpec(player.getUuid(), ParticleSpecActions.toParams(spec), scope);
    }
}
