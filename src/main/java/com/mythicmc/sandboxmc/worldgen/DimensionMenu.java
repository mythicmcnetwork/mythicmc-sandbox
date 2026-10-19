package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.text.Strings;

import com.mythicmc.sandboxmc.menu.Editors;
import com.mythicmc.sandboxmc.menu.EnumPickerMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.worldgen.gen.DimensionConfig;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorDef;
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

    private final GeneratorStore store;
    private final WorldStore worlds;
    private final String genId;

    public DimensionMenu(GeneratorStore store, WorldStore worlds, String genId) {
        super(6, Style.TITLE + Style.smallCaps(Strings.text("worldgen.dimension-menu.title")));
        this.store = store;
        this.worlds = worlds;
        this.genId = genId;
        build();
    }

    @Override
    protected void reopen(Player player) {
        new DimensionMenu(store, worlds, genId).open(player);
    }

    private void build() {
        GeneratorDef gen = store.get(genId);
        DimensionConfig d = gen.dimension;

        valueTile(10, "minecraft:ladder", "#54b4f0", Strings.text("worldgen.dimension-menu.min-y"), String.valueOf(d.minY),
                List.of(Strings.text("worldgen.dimension-menu.min-y.desc")),
                p -> Editors.promptInt(p, Strings.text("worldgen.dimension-menu.min-y"), d.minY, -2032, 0, v -> {
                    d.minY = clampMin(round16(v), d.height);
                    save(gen);
                }, () -> reopen(p)));

        valueTile(12, "minecraft:scaffolding", "#54b4f0", Strings.text("worldgen.dimension-menu.height"), String.valueOf(d.height),
                List.of(Strings.text("worldgen.dimension-menu.height.desc-1"), Strings.text("worldgen.dimension-menu.height.desc-2")),
                p -> Editors.promptInt(p, Strings.text("worldgen.dimension-menu.height"), d.height, 16, MAX_TOP, v -> {
                    d.height = clampHeight(round16(v), d.minY);
                    save(gen);
                }, () -> reopen(p)));

        valueTile(14, "minecraft:compass", "#7be05d", Strings.text("worldgen.dimension-menu.coordinate-scale"), String.valueOf(d.coordinateScale),
                List.of(Strings.text("worldgen.dimension-menu.coordinate-scale.desc-1"), Strings.text("worldgen.dimension-menu.coordinate-scale.desc-2")),
                p -> Editors.promptDouble(p, Strings.text("worldgen.dimension-menu.coordinate-scale"), d.coordinateScale, 0.01, 64.0, v -> {
                    d.coordinateScale = v;
                    save(gen);
                }, () -> reopen(p)));

        valueTile(16, "minecraft:glowstone_dust", "#fcca56", Strings.text("worldgen.dimension-menu.ambient-light"), String.valueOf(d.ambientLight),
                List.of(Strings.text("worldgen.dimension-menu.ambient-light.desc")),
                p -> Editors.promptDouble(p, Strings.text("worldgen.dimension-menu.ambient-light"), d.ambientLight, 0.0, 1.0, v -> {
                    d.ambientLight = (float) v;
                    save(gen);
                }, () -> reopen(p)));

        valueTile(19, "minecraft:spawner", "#F55C5C", Strings.text("worldgen.dimension-menu.monster-spawn-light"), String.valueOf(d.monsterSpawnLightLevel),
                List.of(Strings.text("worldgen.dimension-menu.monster-spawn-light.desc-1"), Strings.text("worldgen.dimension-menu.monster-spawn-light.desc-2")),
                p -> Editors.promptInt(p, Strings.text("worldgen.dimension-menu.monster-spawn-light"), d.monsterSpawnLightLevel, 0, 15, v -> {
                    d.monsterSpawnLightLevel = v;
                    save(gen);
                }, () -> reopen(p)));

        valueTile(21, "minecraft:beacon", "#c792ea", Strings.text("worldgen.dimension-menu.skybox"), d.skybox,
                List.of(Strings.text("worldgen.dimension-menu.skybox.desc")),
                p -> {
                    Sounds.click(p);
                    new EnumPickerMenu<>(Strings.text("worldgen.dimension-menu.skybox"), List.of(DimensionType.Skybox.values()), 0,
                            current(d.skybox), Enum::name, sb -> Material.fromKey("minecraft:light_blue_stained_glass"),
                            (pl, sb) -> { d.skybox = sb.name(); save(gen); reopen(pl); },
                            this::reopen).open(p);
                });

        toggleTile(28, Strings.text("worldgen.dimension-menu.skylight"), d.skylight, p -> { d.skylight = !d.skylight; save(gen); reopen(p); });
        toggleTile(30, Strings.text("worldgen.dimension-menu.ceiling"), d.ceiling, p -> { d.ceiling = !d.ceiling; save(gen); reopen(p); });
        toggleTile(32, Strings.text("worldgen.dimension-menu.fixed-time"), d.fixedTime, p -> { d.fixedTime = !d.fixedTime; save(gen); reopen(p); });

        setBack(new ItemBuilder(Material.fromKey("minecraft:arrow"))
                        .name(Style.NAV + Style.smallCaps(Strings.text("worldgen.dimension-menu.back"))).build(),
                p -> { Sounds.click(p); new GeneratorMenu(store, worlds, genId).open(p); });
        setClose(new ItemBuilder(Material.fromKey("minecraft:barrier"))
                .name(Style.DESTRUCTIVE + Style.smallCaps(Strings.text("worldgen.dimension-menu.close"))).build(), Player::closeInventory);
    }

    private void save(GeneratorDef gen) {
        store.save(gen);
    }

    private static DimensionType.Skybox current(String name) {
        try {
            return DimensionType.Skybox.valueOf(name == null ? "OVERWORLD" : name.toUpperCase());
        } catch (IllegalArgumentException e) {
            return DimensionType.Skybox.OVERWORLD;
        }
    }

    private static int round16(int v) {
        return Math.round(v / 16f) * 16;
    }

    private static int clampMin(int minY, int height) {
        return Math.min(minY, MAX_TOP - height);
    }

    private static int clampHeight(int height, int minY) {
        return Math.max(16, Math.min(height, MAX_TOP - minY));
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.custom(Strings.text("worldgen.dimension-menu.gate"), AdminMode::isActive);
    }
}
