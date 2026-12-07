package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.worldgen.gen.FeatureDef;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.function.BiConsumer;

public final class FeatureMenu extends GeneratorEditorMenu {

    private static final String KEY = "worldgen.feature-menu.";
    private static final List<String> KINDS = List.of("patch", "column", "tree", "disk");

    private final FeatureDef feature;
    private final int backPage;

    public FeatureMenu(GeneratorStore store, WorldStore worlds, String genId, FeatureDef feature, int backPage) {
        super(Strings.text(KEY + "title"), store, worlds, genId);
        this.feature = feature;
        this.backPage = backPage;
        valueTile(10, Material.NAME_TAG, "#c792ea", t("id"), feature.id, List.of(t("id-desc")),
                p -> editSlug(p, feature.id, t("sign-feature-id"), id -> feature.id = id));
        pickTile(12, Material.OAK_SAPLING, "#86d15a", t("kind"), feature.kind, List.of(t("kind-desc-1"), t("kind-desc-2")),
                KINDS, feature.kind, k -> k, k -> Material.OAK_SAPLING, (p, k) -> feature.kind = k);
        blockTile(14, "#7be05d", t("block"), feature.block, List.of(t("block-desc-1"), t("block-desc-2")),
                Material.BARRIER, key -> feature.block = key);
        blockTile(16, "#54e0a0", t("top-block"), feature.topBlock, List.of(t("top-block-desc")), Material.BARRIER,
                key -> feature.topBlock = key);
        intTile(20, Material.LADDER, "#fcca56", "size", 2, feature.size, 1, 16, (p, v) -> feature.size = v);
        intTile(22, Material.COBWEB, "#f5a05c", "rarity", 2, feature.rarity, 1, 64, (p, v) -> feature.rarity = v);
        intTile(24, Material.BUCKET, "#54b4f0", "count-per-chunk", 1, feature.countPerChunk, 0, 256,
                (p, v) -> feature.countPerChunk = v);
        intTile(29, Material.DEEPSLATE, "#9aa0a6", "min-y", 1, feature.minY, -2032, 2032, (p, v) -> feature.minY = v);
        intTile(33, Material.STONE, "#c79a6b", "max-y", 1, feature.maxY, -2032, 2032, (p, v) -> feature.maxY = v);
        valueTile(31, Material.FLOWERING_AZALEA, "#7be05d", t("biomes"),
                feature.biomeWeights.isEmpty() ? t("any") : String.valueOf(feature.biomeWeights.size()),
                List.of(t("biomes-desc-1"), t("biomes-desc-2")),
                p -> new FeatureBiomesMenu(store, worlds, genId, feature, backPage).open(p));
        nav(t("back"), t("close"), p -> new FeaturesMenu(store, worlds, genId, backPage).open(p));
    }

    @Override
    protected void reopen(Player player) {
        new FeatureMenu(store, worlds, genId, feature, backPage).open(player);
    }

    private static String t(String key) {
        return Strings.text(KEY + key);
    }

    /** descLines 1 reads "<setting>-desc", 2 reads "<setting>-desc-1" and "-desc-2". */
    private void intTile(int slot, Material icon, String color, String setting, int descLines, int current, int min,
                         int max, BiConsumer<Player, Integer> set) {
        List<String> description = descLines == 1 ? List.of(t(setting + "-desc"))
                : List.of(t(setting + "-desc-1"), t(setting + "-desc-2"));
        intTile(slot, icon, color, t(setting), description, current, min, max, set);
    }
}
