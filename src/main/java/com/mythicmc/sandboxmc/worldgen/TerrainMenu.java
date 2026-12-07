package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import com.mythicmc.sandboxmc.worldgen.gen.TerrainConfig;
import com.mythicmc.sandboxmc.worldgen.gen.WorldMode;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.function.BiConsumer;

public final class TerrainMenu extends GeneratorEditorMenu {

    private static final String KEY = "worldgen.terrain-menu.";

    public TerrainMenu(GeneratorStore store, WorldStore worlds, String genId) {
        super(Strings.text(KEY + "title"), store, worlds, genId);
        TerrainConfig t = gen.terrain;
        pickTile(10, modeMaterial(t.mode()), "#fcca56", Strings.text(KEY + "world-mode"),
                WorldsMenu.modeName(null, t.mode().name()),
                List.of(Strings.text(KEY + "mode-description-1"), Strings.text(KEY + "mode-description-2")),
                List.of(WorldMode.values()), t.mode(), m -> WorldsMenu.modeName(null, m.name()), TerrainMenu::modeMaterial, (p, m) -> {
                    t.mode = m.name();
                    announce(p, "world-mode", WorldsMenu.modeName(p, m.name()));
                });
        intTile(14, Material.LADDER, "#54b4f0", "base-height", List.of("base-description"), t.baseY,
                (p, v) -> t.baseY = v);
        intTile(16, Material.SCAFFOLDING, "#54e0a0", "min-height", List.of("min-description"), t.minHeight,
                (p, v) -> t.minHeight = v);
        doubleTile(20, Material.GRAVEL, "#c79a6b", "erosion", List.of("erosion-description-1", "erosion-description-2"),
                t.erosionInfluence, -64.0, (p, v) -> t.erosionInfluence = v);
        doubleTile(22, Material.POINTED_DRIPSTONE, "#c792ea", "weirdness", List.of("weirdness-description"),
                t.weirdnessJaggedness, 0.0, (p, v) -> t.weirdnessJaggedness = v);
        doubleTile(24, Material.MOSS_BLOCK, "#7be05d", "detail", List.of("detail-description"),
                t.detailAmplitude, 0.0, (p, v) -> t.detailAmplitude = v);
        nav(Strings.text(KEY + "back"), Strings.text(KEY + "close"), p -> new GeneratorMenu(store, worlds, genId).open(p));
    }

    @Override
    protected void reopen(Player player) {
        new TerrainMenu(store, worlds, genId).open(player);
    }

    @Override
    protected String currentLine(String value) {
        return Style.LORE + Strings.text(KEY + "current-prefix") + value;
    }

    @Override
    protected String editCta() {
        return Strings.text(KEY + "edit-cta");
    }

    private static Material modeMaterial(WorldMode mode) {
        return switch (mode) {
            case FLAT -> Material.SMOOTH_STONE_SLAB;
            case SKY -> Material.WHITE_WOOL;
            case VOID -> Material.BLACK_CONCRETE;
            case LAND -> Material.GRASS_BLOCK;
        };
    }

    private static List<String> lines(List<String> keys) {
        return keys.stream().map(key -> Strings.text(KEY + key)).toList();
    }

    private void intTile(int slot, Material icon, String color, String setting, List<String> description, int current,
                         BiConsumer<Player, Integer> set) {
        intTile(slot, icon, color, Strings.text(KEY + setting), lines(description),
                current, -2032, 2032, (p, v) -> { set.accept(p, v); announce(p, setting, v); });
    }

    private void doubleTile(int slot, Material icon, String color, String setting, List<String> description,
                            double current, double min, BiConsumer<Player, Double> set) {
        doubleTile(slot, icon, color, Strings.text(KEY + setting), lines(description), current, min, 64.0,
                (p, v) -> { set.accept(p, v); announce(p, setting, v); });
    }

    private void announce(Player player, String setting, Object value) {
        announceSet(player, KEY + "feedback.subject", Strings.text(player, KEY + setting), value);
    }
}
