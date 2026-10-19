package com.mythicmc.sandboxmc.engine;

import com.google.gson.JsonObject;

import java.util.UUID;

/** Effect ids are the stable wire contract shared with the catalog. */
public interface ParticleService {

    /**
     * scopeInstance is the instance unique id; the trail renders only while the player is in that house
     * world. A null scope grants nothing renderable.
     */
    void setTrail(UUID player, String effectId, UUID scopeInstance);

    /**
     * specParams carries the effect fields (particle/shape/count/scale/speed/radius, color for dust); null
     * spec clears the trail. See grantEffect for scopeInstance.
     */
    void setTrailSpec(UUID player, JsonObject specParams, UUID scopeInstance);

    String trail(UUID player);

    void clearTrail(UUID player);

    String equippedDisplayName(UUID player);

    static ParticleService noop() {
        return new ParticleService() {
            @Override public void setTrail(UUID player, String effectId, UUID scopeInstance) { }
            @Override public void setTrailSpec(UUID player, JsonObject specParams, UUID scopeInstance) { }
            @Override public String trail(UUID player) { return null; }
            @Override public void clearTrail(UUID player) { }
            @Override public String equippedDisplayName(UUID player) { return null; }
        };
    }
}
