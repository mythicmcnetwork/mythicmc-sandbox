package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.text.Strings;

import com.mythicmc.sandboxmc.menu.Editors;
import com.mythicmc.sandboxmc.menu.EnumPickerMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.Menu;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorDef;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import com.mythicmc.sandboxmc.worldgen.gen.TerrainConfig;
import com.mythicmc.sandboxmc.worldgen.gen.WorldMode;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class TerrainMenu extends Menu {

    private final GeneratorStore store;
    private final WorldStore worlds;
    private final String genId;

    public TerrainMenu(GeneratorStore store, WorldStore worlds, String genId) {
        super(6, Style.TITLE + Style.smallCaps(Strings.text("worldgen.terrain-menu.title")));
        this.store = store;
        this.worlds = worlds;
        this.genId = genId;
        build();
    }

    private void reopen(Player player) {
        new TerrainMenu(store, worlds, genId).open(player);
    }

    private void build() {
        GeneratorDef gen = store.get(genId);
        TerrainConfig t = gen.terrain;

        valueTile(10, modeMaterial(t.mode()), "#fcca56", Strings.text("worldgen.terrain-menu.world-mode"), WorldsMenu.modeName(null, t.mode().name()),
                List.of(Strings.text("worldgen.terrain-menu.mode-description-1"), Strings.text("worldgen.terrain-menu.mode-description-2")),
                p -> {
                    Sounds.click(p);
                    new EnumPickerMenu<>(Strings.text("worldgen.terrain-menu.world-mode"), List.of(WorldMode.values()), 0, t.mode(),
                            m -> WorldsMenu.modeName(null, m.name()), TerrainMenu::modeMaterial,
                            (pl, m) -> {
                                t.mode = m.name();
                                store.save(gen);
                                GeneratorEditorMenu.announceSet(pl, "worldgen.terrain-menu.feedback.subject",
                                        Strings.text(pl, "worldgen.terrain-menu.world-mode"), WorldsMenu.modeName(pl, m.name()));
                                reopen(pl);
                            },
                            this::reopen).open(p);
                });

        valueTile(14, "minecraft:ladder", "#54b4f0", Strings.text("worldgen.terrain-menu.base-height"), String.valueOf(t.baseY),
                List.of(Strings.text("worldgen.terrain-menu.base-description")),
                p -> Editors.promptInt(p, Strings.text("worldgen.terrain-menu.base-height"), t.baseY, -2032, 2032, v -> {
                    t.baseY = v;
                    store.save(gen);
                    GeneratorEditorMenu.announceSet(p, "worldgen.terrain-menu.feedback.subject",
                            Strings.text(p, "worldgen.terrain-menu.base-height"), v);
                }, () -> reopen(p)));

        valueTile(16, "minecraft:scaffolding", "#54e0a0", Strings.text("worldgen.terrain-menu.min-height"), String.valueOf(t.minHeight),
                List.of(Strings.text("worldgen.terrain-menu.min-description")),
                p -> Editors.promptInt(p, Strings.text("worldgen.terrain-menu.min-height"), t.minHeight, -2032, 2032, v -> {
                    t.minHeight = v;
                    store.save(gen);
                    GeneratorEditorMenu.announceSet(p, "worldgen.terrain-menu.feedback.subject",
                            Strings.text(p, "worldgen.terrain-menu.min-height"), v);
                }, () -> reopen(p)));

        valueTile(20, "minecraft:gravel", "#c79a6b", Strings.text("worldgen.terrain-menu.erosion"), String.valueOf(t.erosionInfluence),
                List.of(Strings.text("worldgen.terrain-menu.erosion-description-1"), Strings.text("worldgen.terrain-menu.erosion-description-2")),
                p -> Editors.promptDouble(p, Strings.text("worldgen.terrain-menu.erosion"), t.erosionInfluence, -64.0, 64.0, v -> {
                    t.erosionInfluence = v;
                    store.save(gen);
                    GeneratorEditorMenu.announceSet(p, "worldgen.terrain-menu.feedback.subject",
                            Strings.text(p, "worldgen.terrain-menu.erosion"), v);
                }, () -> reopen(p)));

        valueTile(22, "minecraft:pointed_dripstone", "#c792ea", Strings.text("worldgen.terrain-menu.weirdness"),
                String.valueOf(t.weirdnessJaggedness),
                List.of(Strings.text("worldgen.terrain-menu.weirdness-description")),
                p -> Editors.promptDouble(p, Strings.text("worldgen.terrain-menu.weirdness"), t.weirdnessJaggedness, 0.0, 64.0, v -> {
                    t.weirdnessJaggedness = v;
                    store.save(gen);
                    GeneratorEditorMenu.announceSet(p, "worldgen.terrain-menu.feedback.subject",
                            Strings.text(p, "worldgen.terrain-menu.weirdness"), v);
                }, () -> reopen(p)));

        valueTile(24, "minecraft:moss_block", "#7be05d", Strings.text("worldgen.terrain-menu.detail"), String.valueOf(t.detailAmplitude),
                List.of(Strings.text("worldgen.terrain-menu.detail-description")),
                p -> Editors.promptDouble(p, Strings.text("worldgen.terrain-menu.detail"), t.detailAmplitude, 0.0, 64.0, v -> {
                    t.detailAmplitude = v;
                    store.save(gen);
                    GeneratorEditorMenu.announceSet(p, "worldgen.terrain-menu.feedback.subject",
                            Strings.text(p, "worldgen.terrain-menu.detail"), v);
                }, () -> reopen(p)));

        setBack(new ItemBuilder(Material.fromKey("minecraft:arrow"))
                        .name(Style.NAV + Style.smallCaps(Strings.text("worldgen.terrain-menu.back"))).build(),
                p -> { Sounds.click(p); new GeneratorMenu(store, worlds, genId).open(p); });
        setClose(new ItemBuilder(Material.fromKey("minecraft:barrier"))
                .name(Style.DESTRUCTIVE + Style.smallCaps(Strings.text("worldgen.terrain-menu.close"))).build(), Player::closeInventory);
    }

    private static Material modeMaterial(WorldMode mode) {
        return switch (mode) {
            case FLAT -> Material.fromKey("minecraft:smooth_stone_slab");
            case SKY -> Material.fromKey("minecraft:white_wool");
            case VOID -> Material.fromKey("minecraft:black_concrete");
            default -> Material.fromKey("minecraft:grass_block");
        };
    }

    private void valueTile(int slot, Material material, String color, String label, String value,
                           List<String> description, Consumer<Player> handler) {
        List<String> lore = new ArrayList<>(description);
        lore.add("");
        lore.add(Style.LORE + Strings.text("worldgen.terrain-menu.current-prefix") + value);
        lore.add("");
        lore.add(Style.CTA + Style.smallCaps(Strings.text("worldgen.terrain-menu.edit-cta")));
        setButton(slot, new ItemBuilder(material).name(color + Style.smallCaps(label)).lore(lore).build(),
                p -> { Sounds.click(p); handler.accept(p); });
    }

    private void valueTile(int slot, String materialKey, String color, String label, String value,
                           List<String> description, Consumer<Player> handler) {
        valueTile(slot, Material.fromKey(materialKey), color, label, value, description, handler);
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.custom("worldgen authoring is staff only, matching /worlds and /generators", AdminMode::isActive);
    }
}
