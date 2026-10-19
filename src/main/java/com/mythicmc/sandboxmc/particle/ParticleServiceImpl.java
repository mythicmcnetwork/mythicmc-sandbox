package com.mythicmc.sandboxmc.particle;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ParticleService;
import com.mythicmc.sandboxmc.core.placeholder.Placeholders;
import com.mythicmc.sandboxmc.core.text.Text;
import com.mythicmc.sandboxmc.text.Strings;

import java.util.UUID;

/**
 * The engine's {@link ParticleService} seam: trail methods delegate to {@link ParticleManager}. Registers the {@code
 * %particle_equipped%} token (alias {@code %trail%}).
 */
public final class ParticleServiceImpl implements ParticleService {

    private final ParticleStore store;

    public ParticleServiceImpl(ParticleStore store) {
        this.store = store;
        Placeholders.register("particle_equipped", Strings.text("particle.particle-service-impl.placeholder.description"),
                player -> {
                    String name = equippedDisplayName(player.getUuid());
                    return name != null ? name : Strings.text("particle.particle-service-impl.placeholder.none");
                });
        Placeholders.alias("trail", "particle_equipped");
    }

    @Override
    public void setTrail(UUID player, String effectId, UUID scopeInstance) {
        ParticleManager.setTrail(player, effectId, scopeInstance);
    }

    @Override
    public void setTrailSpec(UUID player, JsonObject specParams, UUID scopeInstance) {
        if (specParams == null) {
            ParticleManager.clearTrail(player);
            return;
        }
        ParticleManager.setTrailSpec(player, ParticleSpecActions.fromParams(specParams), scopeInstance);
    }

    @Override
    public String trail(UUID player) {
        return ParticleManager.trail(player);
    }

    @Override
    public void clearTrail(UUID player) {
        ParticleManager.clearTrail(player);
    }

    @Override
    public String equippedDisplayName(UUID player) {
        String id = store.trailId(player);
        if (id != null) {
            ParticleEffect fx = ParticleCatalog.effect(id);
            if (fx != null) {
                return Text.legacy(fx.gradientName());
            }
        }
        ParticleSpec spec = store.trailSpec(player);
        if (spec == null) {
            return null;
        }
        // A studio-built trail has no preset name: label it by shape, tinted if coloured.
        String label = Strings.text("particle.particle-service-impl.custom-label", "shape", spec.shapeEnum().displayName());
        return spec.colored ? String.format("#%06X", spec.color & 0xFFFFFF) + label : "&f" + label;
    }
}
