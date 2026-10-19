package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Strings;

import com.mythicmc.sandboxmc.menu.ConfirmMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.PaginatedMenu;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sign.SignInput;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.worldgen.gen.FeatureDef;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorDef;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class FeaturesMenu extends PaginatedMenu<FeatureDef> {

    private static final int ROWS = 6;

    private final GeneratorStore store;
    private final WorldStore worlds;
    private final String genId;

    public FeaturesMenu(GeneratorStore store, WorldStore worlds, String genId, int page) {
        super(ROWS, Style.TITLE + Style.smallCaps(Strings.text("worldgen.features-menu.title")), new ArrayList<>(store.get(genId).features), page);
        this.store = store;
        this.worlds = worlds;
        this.genId = genId;
    }

    private static Material icon(String key) {
        Material m = key == null ? null : Material.fromKey(key);
        return m == null ? Material.fromKey("minecraft:oak_sapling") : m;
    }

    @Override
    protected ItemStack render(FeatureDef feature, int globalIndex) {
        String biomes = feature.biomeWeights.isEmpty() ? "any" : String.valueOf(feature.biomeWeights.size());
        return new ItemBuilder(icon(feature.block))
                .name("#86d15a" + Style.smallCaps(feature.id))
                .lore(Style.LORE + Strings.text("worldgen.features-menu.kind") + feature.kind,
                        Style.LORE + Strings.text("worldgen.features-menu.per-chunk") + feature.countPerChunk,
                        Style.LORE + Strings.text("worldgen.features-menu.biomes") + biomes,
                        "",
                        Style.CTA + Style.smallCaps(Strings.text("worldgen.features-menu.click-to-edit")),
                        Style.LORE + Style.smallCaps(Strings.text("worldgen.features-menu.right-click")) + Strings.text("worldgen.features-menu.to-remove"))
                .build();
    }

    @Override
    protected void onClick(Player player, FeatureDef feature, int globalIndex) {
        Sounds.click(player);
        new FeatureMenu(store, worlds, genId, feature, page()).open(player);
    }

    @Override
    protected void onRightClick(Player player, FeatureDef feature, int globalIndex) {
        Sounds.click(player);
        ItemStack q = new ItemBuilder(icon(feature.block))
                .name(Style.DESTRUCTIVE + Style.smallCaps(Strings.text("worldgen.features-menu.remove-prefix") + feature.id))
                .lore(Style.LORE + Strings.text("worldgen.features-menu.cannot-undo")).build();
        new ConfirmMenu(Strings.text("worldgen.features-menu.remove-title"), q, p -> {
            GeneratorDef gen = store.get(genId);
            gen.features.remove(feature);
            store.save(gen);
            Sounds.success(p);
            Msg.changed(p, Msg.WARN, "worldgen.features-menu.feedback.subject",
                    "worldgen.features-menu.feedback.removed", "id", MiniText.escape(feature.id));
            new FeaturesMenu(store, worlds, genId, 0).open(p);
        }, p -> new FeaturesMenu(store, worlds, genId, page()).open(p)).open(player);
    }

    @Override
    protected void openPage(Player player, int targetPage) {
        new FeaturesMenu(store, worlds, genId, targetPage).open(player);
    }

    @Override
    protected void onLayout(int placedOnThisPage) {
        if (placedOnThisPage < perPage()) {
            setButton(contentSlot(placedOnThisPage), new ItemBuilder(Material.fromKey("minecraft:nether_star"))
                    .name("#86d15a" + Style.smallCaps(Strings.text("worldgen.features-menu.add")))
                    .lore(Style.LORE + Strings.text("worldgen.features-menu.add-desc-1"),
                            Style.LORE + Strings.text("worldgen.features-menu.add-desc-2"),
                            "",
                            Style.CTA + Style.smallCaps(Strings.text("worldgen.features-menu.click-to-add")))
                    .build(), this::addFeature);
        }
        setBack(new ItemBuilder(Material.fromKey("minecraft:arrow"))
                        .name(Style.NAV + Style.smallCaps(Strings.text("worldgen.features-menu.back"))).build(),
                p -> { Sounds.click(p); new GeneratorMenu(store, worlds, genId).open(p); });
    }

    private void addFeature(Player player) {
        Sounds.click(player);
        SignInput.open(player, List.of("", "↑ ↑ ↑ ↑ ↑", Style.smallCaps(Strings.text("worldgen.features-menu.sign-feature-id")), ""), id -> {
            String slug = id == null ? "" : id.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]+", "_")
                    .replaceAll("^_+|_+$", "");
            if (slug.isEmpty()) {
                Sounds.fail(player);
                new FeaturesMenu(store, worlds, genId, page()).open(player);
                return;
            }
            GeneratorDef gen = store.get(genId);
            FeatureDef feature = new FeatureDef();
            feature.id = slug;
            gen.features.add(feature);
            store.save(gen);
            Sounds.success(player);
            player.sendActionBar(Msg.plain(Msg.SUCCESS, Strings.text("worldgen.features-menu.actionbar", "id", slug)));
            Msg.changed(player, Msg.SUCCESS, "worldgen.features-menu.feedback.subject",
                    "worldgen.features-menu.feedback.created", "id", MiniText.escape(slug));
            new FeatureMenu(store, worlds, genId, feature, 0).open(player);
        });
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.custom(Strings.text("worldgen.features-menu.gate"), AdminMode::isActive);
    }
}
