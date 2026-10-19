package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.text.Strings;

import com.mythicmc.sandboxmc.menu.Editors;
import com.mythicmc.sandboxmc.menu.EnumPickerMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.MaterialPickerMenu;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sign.SignInput;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.worldgen.gen.FeatureDef;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorDef;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.Locale;

public final class FeatureMenu extends GeneratorEditorMenu {

    private static final List<String> KINDS = List.of("patch", "column", "tree", "disk");

    private final GeneratorStore store;
    private final WorldStore worlds;
    private final String genId;
    private final FeatureDef feature;
    private final int backPage;

    public FeatureMenu(GeneratorStore store, WorldStore worlds, String genId, FeatureDef feature, int backPage) {
        super(6, Style.TITLE + Style.smallCaps(Strings.text("worldgen.feature-menu.title")));
        this.store = store;
        this.worlds = worlds;
        this.genId = genId;
        this.feature = feature;
        this.backPage = backPage;
        build();
    }

    @Override
    protected void reopen(Player player) {
        new FeatureMenu(store, worlds, genId, feature, backPage).open(player);
    }

    private void build() {
        GeneratorDef gen = store.get(genId);

        valueTile(10, "minecraft:name_tag", "#c792ea", Strings.text("worldgen.feature-menu.id"), feature.id,
                List.of(Strings.text("worldgen.feature-menu.id-desc")), this::rename);

        valueTile(12, "minecraft:oak_sapling", "#86d15a", Strings.text("worldgen.feature-menu.kind"), feature.kind,
                List.of(Strings.text("worldgen.feature-menu.kind-desc-1"), Strings.text("worldgen.feature-menu.kind-desc-2")),
                p -> {
                    Sounds.click(p);
                    new EnumPickerMenu<>(Strings.text("worldgen.feature-menu.kind"), KINDS, 0, feature.kind,
                            s -> s, s -> Material.fromKey("minecraft:oak_sapling"),
                            (pl, s) -> { feature.kind = s; store.save(gen); reopen(pl); },
                            this::reopen).open(p);
                });

        blockTile(14, "#7be05d", Strings.text("worldgen.feature-menu.block"), feature.block,
                List.of(Strings.text("worldgen.feature-menu.block-desc-1"), Strings.text("worldgen.feature-menu.block-desc-2")), "minecraft:barrier",
                key -> { feature.block = key; store.save(gen); });

        blockTile(16, "#54e0a0", Strings.text("worldgen.feature-menu.top-block"), feature.topBlock,
                List.of(Strings.text("worldgen.feature-menu.top-block-desc")), "minecraft:barrier",
                key -> { feature.topBlock = key; store.save(gen); });

        valueTile(20, "minecraft:ladder", "#fcca56", Strings.text("worldgen.feature-menu.size"), String.valueOf(feature.size),
                List.of(Strings.text("worldgen.feature-menu.size-desc-1"), Strings.text("worldgen.feature-menu.size-desc-2")),
                p -> Editors.promptInt(p, Strings.text("worldgen.feature-menu.size"), feature.size, 1, 16, v -> {
                    feature.size = v;
                    store.save(gen);
                }, () -> reopen(p)));

        valueTile(22, "minecraft:cobweb", "#f5a05c", Strings.text("worldgen.feature-menu.rarity"), String.valueOf(feature.rarity),
                List.of(Strings.text("worldgen.feature-menu.rarity-desc-1"), Strings.text("worldgen.feature-menu.rarity-desc-2")),
                p -> Editors.promptInt(p, Strings.text("worldgen.feature-menu.rarity"), feature.rarity, 1, 64, v -> {
                    feature.rarity = v;
                    store.save(gen);
                }, () -> reopen(p)));

        valueTile(24, "minecraft:bucket", "#54b4f0", Strings.text("worldgen.feature-menu.count-per-chunk"), String.valueOf(feature.countPerChunk),
                List.of(Strings.text("worldgen.feature-menu.count-per-chunk-desc")),
                p -> Editors.promptInt(p, Strings.text("worldgen.feature-menu.count-per-chunk"), feature.countPerChunk, 0, 256, v -> {
                    feature.countPerChunk = v;
                    store.save(gen);
                }, () -> reopen(p)));

        valueTile(29, "minecraft:deepslate", "#9aa0a6", Strings.text("worldgen.feature-menu.min-y"), String.valueOf(feature.minY),
                List.of(Strings.text("worldgen.feature-menu.min-y-desc")),
                p -> Editors.promptInt(p, Strings.text("worldgen.feature-menu.min-y"), feature.minY, -2032, 2032, v -> {
                    feature.minY = v;
                    store.save(gen);
                }, () -> reopen(p)));

        valueTile(33, "minecraft:stone", "#c79a6b", Strings.text("worldgen.feature-menu.max-y"), String.valueOf(feature.maxY),
                List.of(Strings.text("worldgen.feature-menu.max-y-desc")),
                p -> Editors.promptInt(p, Strings.text("worldgen.feature-menu.max-y"), feature.maxY, -2032, 2032, v -> {
                    feature.maxY = v;
                    store.save(gen);
                }, () -> reopen(p)));

        String biomes = feature.biomeWeights.isEmpty() ? Strings.text("worldgen.feature-menu.any") : String.valueOf(feature.biomeWeights.size());
        valueTile(31, "minecraft:flowering_azalea", "#7be05d", Strings.text("worldgen.feature-menu.biomes"), biomes,
                List.of(Strings.text("worldgen.feature-menu.biomes-desc-1"), Strings.text("worldgen.feature-menu.biomes-desc-2")),
                p -> { Sounds.click(p); new FeatureBiomesMenu(store, worlds, genId, feature, backPage).open(p); });

        setBack(new ItemBuilder(Material.fromKey("minecraft:arrow"))
                        .name(Style.NAV + Style.smallCaps(Strings.text("worldgen.feature-menu.back"))).build(),
                p -> { Sounds.click(p); new FeaturesMenu(store, worlds, genId, backPage).open(p); });
        setClose(new ItemBuilder(Material.fromKey("minecraft:barrier"))
                .name(Style.DESTRUCTIVE + Style.smallCaps(Strings.text("worldgen.feature-menu.close"))).build(), Player::closeInventory);
    }

    private void rename(Player player) {
        Sounds.click(player);
        GeneratorDef gen = store.get(genId);
        SignInput.open(player, List.of(feature.id == null ? "" : feature.id, "↑ ↑ ↑ ↑ ↑",
                Style.smallCaps(Strings.text("worldgen.feature-menu.sign-feature-id")), ""), id -> {
            String slug = id == null ? "" : id.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]+", "_")
                    .replaceAll("^_+|_+$", "");
            if (slug.isEmpty()) {
                Sounds.fail(player);
            } else {
                feature.id = slug;
                store.save(gen);
                Sounds.success(player);
            }
            reopen(player);
        });
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.custom(Strings.text("worldgen.feature-menu.gate"), AdminMode::isActive);
    }
}
