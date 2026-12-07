package com.mythicmc.sandboxmc.worldgen.gen;

import net.kyori.adventure.key.Key;
import net.minestom.server.MinecraftServer;
import net.minestom.server.registry.RegistryKey;
import net.minestom.server.utils.IntProvider;
import net.minestom.server.world.DimensionType;

/**
 * A custom dimension must be registered before its instance exists. Keys are content-addressed (sandbox:dim_<hash>),
 * so identical settings share one registered dimension. The registry is the dedup source of truth: look the key up
 * first, since Minestom forbids registering a key twice.
 */
public final class DimensionFactory {

    private DimensionFactory() {
    }

    public static synchronized RegistryKey<DimensionType> register(DimensionConfig config) {
        String id = "sandbox:dim_" + Integer.toHexString(Hashing.hashString(GeneratorDef.JSON.toJson(config)));
        var registry = MinecraftServer.getDimensionTypeRegistry();
        RegistryKey<DimensionType> existing = registry.getKey(Key.key(id));
        return existing != null ? existing : registry.register(id, build(config));
    }

    public static DimensionType build(DimensionConfig config) {
        DimensionType.Builder builder = DimensionType.builder()
                .minY(config.minY)
                .height(config.height)
                .logicalHeight(config.logicalHeight)
                .coordinateScale(config.coordinateScale)
                .skylight(config.skylight)
                .ceiling(config.ceiling)
                .ambientLight(config.ambientLight)
                .monsterSpawnLightLevel(new IntProvider.Constant(config.monsterSpawnLightLevel))
                .infiniburn(config.infiniburn)
                .fixedTime(config.fixedTime)
                .skybox(GenContext.enumOr(DimensionType.Skybox.class, config.skybox, DimensionType.Skybox.OVERWORLD));
        EnvAttrs.applyAttributes(builder, config.attributes);
        return builder.build();
    }
}
