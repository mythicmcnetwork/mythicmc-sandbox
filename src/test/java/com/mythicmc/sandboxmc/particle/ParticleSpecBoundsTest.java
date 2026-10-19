package com.mythicmc.sandboxmc.particle;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ParticleSpecBoundsTest {

    @Test void hugeValuesAreClampedToTheStudioLimits() {
        ParticleSpec spec = new ParticleSpec("minecraft:flame", ParticleShape.TRAIL, Integer.MAX_VALUE, 1e9f, 1e9, Double.NaN).bounded();
        assertEquals(ParticleSpec.MAX_COUNT, spec.count);
        assertEquals(ParticleSpec.MAX_SCALE, spec.scale);
        assertEquals(ParticleSpec.MAX_SPEED, spec.speed);
        assertEquals(0.6, spec.radius);
    }

    @Test void paramsFromTheWebEditorAreBounded() {
        JsonObject p = new JsonObject();
        p.addProperty("particle", "minecraft:flame");
        p.addProperty("count", 2_000_000_000);
        p.addProperty("speed", -5);
        ParticleSpec spec = ParticleSpecActions.fromParams(p);
        assertEquals(ParticleSpec.MAX_COUNT, spec.count);
        assertEquals(0, spec.speed);
    }
}
