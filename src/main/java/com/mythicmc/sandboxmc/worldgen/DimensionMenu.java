package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.worldgen.gen.DimensionConfig;
import com.mythicmc.sandboxmc.worldgen.gen.GenContext;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;
import net.minestom.server.world.DimensionType;

import java.util.List;

/**
 * A world must be rebuilt to feel the new envelope. minY and height stay multiples of 16 with minY + height <= 2032.
 */
public final class DimensionMenu extends GeneratorEditorMenu {

    private static final int MAX_TOP = 2032;

    public DimensionMenu(GeneratorStore store, WorldStore worlds, String genId) {
        super(Strings.text("worldgen.dimension-menu.title"), store, worlds, genId);
        build();
    }

    @Override
    protected void reopen(Player player) {
        new DimensionMenu(store, worlds, genId).open(player);
    }

    private static String t(String key) {
        return Strings.text("worldgen.dimension-menu." + key);
    }

    private void build() {
        DimensionConfig d = gen.dimension;
        intTile(10, Material.LADDER, "#54b4f0", t("min-y"), List.of(t("min-y.desc")), d.minY, -2032, 0,
                (p, v) -> d.minY = Math.min(round16(v), MAX_TOP - d.height));
        intTile(12, Material.SCAFFOLDING, "#54b4f0", t("height"), List.of(t("height.desc-1"), t("height.desc-2")),
                d.height, 16, MAX_TOP, (p, v) -> d.height = Math.max(16, Math.min(round16(v), MAX_TOP - d.minY)));
        doubleTile(14, Material.COMPASS, "#7be05d", t("coordinate-scale"),
                List.of(t("coordinate-scale.desc-1"), t("coordinate-scale.desc-2")), d.coordinateScale, 0.01, 64.0,
                (p, v) -> d.coordinateScale = v);
        doubleTile(16, Material.GLOWSTONE_DUST, "#fcca56", t("ambient-light"), List.of(t("ambient-light.desc")),
                d.ambientLight, 0.0, 1.0, (p, v) -> d.ambientLight = v.floatValue());
        intTile(19, Material.SPAWNER, "#F55C5C", t("monster-spawn-light"),
                List.of(t("monster-spawn-light.desc-1"), t("monster-spawn-light.desc-2")), d.monsterSpawnLightLevel,
                0, 15, (p, v) -> d.monsterSpawnLightLevel = v);
        pickTile(21, Material.BEACON, "#c792ea", t("skybox"), d.skybox, List.of(t("skybox.desc")),
                List.of(DimensionType.Skybox.values()),
                GenContext.enumOr(DimensionType.Skybox.class, d.skybox, DimensionType.Skybox.OVERWORLD), Enum::name,
                sb -> Material.LIGHT_BLUE_STAINED_GLASS, (p, sb) -> d.skybox = sb.name());
        toggleTile(28, t("skylight"), d.skylight, () -> d.skylight = !d.skylight);
        toggleTile(30, t("ceiling"), d.ceiling, () -> d.ceiling = !d.ceiling);
        toggleTile(32, t("fixed-time"), d.fixedTime, () -> d.fixedTime = !d.fixedTime);
        nav(t("back"), t("close"), p -> new GeneratorMenu(store, worlds, genId).open(p));
    }

    private static int round16(int v) {
        return Math.round(v / 16f) * 16;
    }
}
