package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Strings;

import com.mythicmc.sandboxmc.menu.ColorEditorMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.PaginatedMenu;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.worldgen.gen.CustomBiome;
import com.mythicmc.sandboxmc.worldgen.gen.FeatureDef;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorDef;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;

/** Weight 0 = off; an empty map means the feature spawns in every biome. */
public final class FeatureBiomesMenu extends PaginatedMenu<CustomBiome> {

    private static final int ROWS = 6;

    private final GeneratorStore store;
    private final WorldStore worlds;
    private final String genId;
    private final FeatureDef feature;
    private final int backPage;

    public FeatureBiomesMenu(GeneratorStore store, WorldStore worlds, String genId, FeatureDef feature, int backPage) {
        this(store, worlds, genId, feature, backPage, 0);
    }

    private FeatureBiomesMenu(GeneratorStore store, WorldStore worlds, String genId, FeatureDef feature,
                              int backPage, int page) {
        super(ROWS, Style.TITLE + Style.smallCaps(Strings.text("worldgen.feature-biomes-menu.title")), new ArrayList<>(store.get(genId).biomes), page);
        this.store = store;
        this.worlds = worlds;
        this.genId = genId;
        this.feature = feature;
        this.backPage = backPage;
    }

    @Override
    protected ItemStack render(CustomBiome biome, int globalIndex) {
        int weight = feature.biomeWeights.getOrDefault(biome.id, 0);
        String weightText = weight == 0 ? Strings.text("worldgen.feature-biomes-menu.off") : String.valueOf(weight);
        String color = ColorEditorMenu.hex(biome.style == null ? 0x91BD59 : biome.style.grass);
        return new ItemBuilder(Material.fromKey(biome.iconKey == null ? "minecraft:grass_block" : biome.iconKey))
                .name(color + Style.smallCaps(biome.displayName == null ? biome.id : biome.displayName))
                .lore(Style.LORE + Strings.text("worldgen.feature-biomes-menu.weight") + weightText,
                        "",
                        Style.LORE + Strings.text("worldgen.feature-biomes-menu.none-selected"),
                        "",
                        Style.CTA + Style.smallCaps(Strings.text("worldgen.feature-biomes-menu.click-to-cycle")))
                .build();
    }

    @Override
    protected void onClick(Player player, CustomBiome biome, int globalIndex) {
        Sounds.click(player);
        GeneratorDef gen = store.get(genId);
        int weight = feature.biomeWeights.getOrDefault(biome.id, 0);
        int next = (weight + 1) % 4;
        if (next == 0) {
            feature.biomeWeights.remove(biome.id);
        } else {
            feature.biomeWeights.put(biome.id, next);
        }
        store.save(gen);
        String biomeName = MiniText.escape(biome.displayName == null ? biome.id : biome.displayName);
        if (next == 0) {
            Msg.changed(player, Msg.WARN, "worldgen.feature-biomes-menu.feedback.subject",
                    "worldgen.feature-biomes-menu.feedback.off", "feature", MiniText.escape(feature.id), "biome", biomeName);
        } else {
            Msg.changed(player, Msg.SUCCESS, "worldgen.feature-biomes-menu.feedback.subject",
                    "worldgen.feature-biomes-menu.feedback.weight", "feature", MiniText.escape(feature.id),
                    "biome", biomeName, "weight", next);
        }
        new FeatureBiomesMenu(store, worlds, genId, feature, backPage, page()).open(player);
    }

    @Override
    protected void openPage(Player player, int targetPage) {
        new FeatureBiomesMenu(store, worlds, genId, feature, backPage, targetPage).open(player);
    }

    @Override
    protected void onLayout(int placedOnThisPage) {
        setBack(new ItemBuilder(Material.fromKey("minecraft:arrow"))
                        .name(Style.NAV + Style.smallCaps(Strings.text("worldgen.feature-biomes-menu.back"))).build(),
                p -> { Sounds.click(p); new FeatureMenu(store, worlds, genId, feature, backPage).open(p); });
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.custom(Strings.text("worldgen.feature-biomes-menu.gate"), AdminMode::isActive);
    }
}
