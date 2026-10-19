package com.mythicmc.sandboxmc.particle;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionInstance;

import java.util.List;

/**
 * Bridges a {@link ParticleSpec} to and from an {@link ActionInstance} so a Studio effect lives as a one-action preset.
 * {@link #TYPE} is only a storage discriminator; there is no runnable spawn_particle action.
 */
public final class ParticleSpecActions {

    public static final String TYPE = "spawn_particle";

    private ParticleSpecActions() {
    }

    public static ActionInstance toAction(ParticleSpec spec) {
        JsonObject p = toParams(spec);
        p.addProperty("anchor", "player");
        return new ActionInstance(TYPE, p);
    }

    public static ParticleSpec fromAction(ActionInstance action) {
        return fromParams(action == null ? null : action.params);
    }

    public static JsonObject toParams(ParticleSpec spec) {
        JsonObject p = new JsonObject();
        writeParams(p, spec);
        return p;
    }

    /**
     * Writes {@code spec} onto {@code target} in place, clearing a stale {@code color}/{@code effect} so the raw
     * particle defines the effect.
     */
    public static void writeParams(JsonObject target, ParticleSpec spec) {
        target.addProperty("particle", spec.particle);
        target.addProperty("shape", spec.shapeEnum().name());
        target.addProperty("count", spec.count);
        target.addProperty("scale", spec.scale);
        target.addProperty("speed", spec.speed);
        target.addProperty("radius", spec.radius);
        if (spec.colored) {
            target.addProperty("color", String.format("#%06X", spec.color & 0xFFFFFF));
        } else {
            target.remove("color");
        }
        target.remove("effect");
    }

    /**
     * The spec in a params object: a raw {@code particle} key wins, else a named catalog {@code effect}, else the
     * default; overrides then apply.
     */
    public static ParticleSpec fromParams(JsonObject p) {
        if (p == null) {
            return new ParticleSpec();
        }
        ParticleSpec spec;
        if (has(p, "particle")) {
            spec = new ParticleSpec();
            spec.particle = p.get("particle").getAsString();
        } else if (has(p, "effect")) {
            spec = ParticleCatalog.spec(p.get("effect").getAsString());
        } else {
            spec = new ParticleSpec();
        }
        if (has(p, "shape")) {
            spec.shape = ParticleShape.of(p.get("shape").getAsString()).name();
        }
        if (p.has("count")) {
            spec.count = p.get("count").getAsInt();
        }
        if (p.has("scale")) {
            spec.scale = (float) p.get("scale").getAsDouble();
        }
        if (p.has("speed")) {
            spec.speed = p.get("speed").getAsDouble();
        }
        if (p.has("radius")) {
            spec.radius = p.get("radius").getAsDouble();
        }
        if (has(p, "color")) {
            spec.colored = true;
            spec.particle = "minecraft:dust";
            spec.color = parseHex(p.get("color").getAsString(), spec.color);
        }
        return spec.bounded();
    }

    public static boolean isParticlePreset(List<ActionInstance> body) {
        return body != null && body.size() == 1 && body.get(0) != null && TYPE.equals(body.get(0).typeId);
    }

    private static boolean has(JsonObject p, String key) {
        return p.has(key) && !p.get(key).isJsonNull() && !p.get(key).getAsString().isBlank();
    }

    private static int parseHex(String raw, int def) {
        String s = raw.trim();
        if (s.startsWith("#")) {
            s = s.substring(1);
        }
        try {
            return (int) (Long.parseLong(s, 16) & 0xFFFFFF);
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
