package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.menu.ColorEditorMenu;
import com.mythicmc.sandboxmc.menu.EnumPickerMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.Menu;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.worldgen.gen.BiomeStyle;
import com.mythicmc.sandboxmc.worldgen.gen.CustomBiome;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorDef;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import net.minestom.server.color.Color;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.world.biome.BiomeEffects;

import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** Players rejoin a world to see new biome colours. */
public final class BiomeColorsMenu extends Menu {

    private final GeneratorStore store;
    private final WorldStore worlds;
    private final String genId;
    private final CustomBiome biome;
    private final int backPage;

    public BiomeColorsMenu(GeneratorStore store, WorldStore worlds, String genId, CustomBiome biome, int backPage) {
        super(6, Style.TITLE + Style.smallCaps("colors"));
        this.store = store;
        this.worlds = worlds;
        this.genId = genId;
        this.biome = biome;
        this.backPage = backPage;
        build();
    }

    private void reopen(Player player) {
        new BiomeColorsMenu(store, worlds, genId, biome, backPage).open(player);
    }

    private void build() {
        GeneratorDef gen = store.get(genId);
        BiomeStyle s = biome.style;

        swatch(10, "grass color", () -> s.grass, v -> { s.grass = v; store.save(gen); });
        swatch(11, "foliage color", () -> s.foliage, v -> { s.foliage = v; store.save(gen); });
        swatch(12, "dry foliage color", () -> s.dryFoliage, v -> { s.dryFoliage = v; store.save(gen); });
        swatch(13, "water color", () -> s.water, v -> { s.water = v; store.save(gen); });
        swatch(14, "sky color", () -> s.sky, v -> { s.sky = v; store.save(gen); });
        swatch(15, "fog color", () -> s.fog, v -> { s.fog = v; store.save(gen); });
        swatch(16, "water fog color", () -> s.waterFog, v -> { s.waterFog = v; store.save(gen); });

        setButton(31, new ItemBuilder(Material.fromKey("minecraft:fern"))
                        .name("#7be05d" + Style.smallCaps("grass color modifier"))
                        .lore(Style.LORE + "Current: &f" + WorldsMenu.capitalize(
                                        s.grassColorModifier == null ? "NONE" : s.grassColorModifier),
                                Style.LORE + "DARK_FOREST darkens, SWAMP recolours.",
                                "",
                                Style.CTA + Style.smallCaps("click to change"))
                        .build(),
                p -> {
                    Sounds.click(p);
                    new EnumPickerMenu<>("grass modifier", List.of(BiomeEffects.GrassColorModifier.values()), 0,
                            modifier(s.grassColorModifier), m -> WorldsMenu.capitalize(m.name()),
                            m -> Material.fromKey("minecraft:fern"),
                            (pl, m) -> {
                                s.grassColorModifier = m.name();
                                store.save(gen);
                                announce(pl, "grass color modifier", WorldsMenu.capitalize(m.name()));
                                reopen(pl);
                            },
                            this::reopen).open(p);
                });

        setBack(new ItemBuilder(Material.fromKey("minecraft:arrow"))
                        .name(Style.NAV + Style.smallCaps("back to biome")).build(),
                p -> { Sounds.click(p); new BiomeMenu(store, worlds, genId, biome, backPage).open(p); });
        setClose(new ItemBuilder(Material.fromKey("minecraft:barrier"))
                .name(Style.DESTRUCTIVE + Style.smallCaps("close")).build(), Player::closeInventory);
    }

    private void swatch(int slot, String label, IntSupplier get, IntConsumer set) {
        int rgb = get.getAsInt() & 0xFFFFFF;
        ItemStack tile = new ItemBuilder(Material.fromKey("minecraft:leather_chestplate"))
                .name("&f" + Style.smallCaps(label))
                .lore(Style.LORE + "Current: &f" + ColorEditorMenu.hex(rgb),
                        "",
                        Style.CTA + Style.smallCaps("click to recolour"))
                .build()
                .with(DataComponents.DYED_COLOR, new Color(rgb));
        setButton(slot, tile, p -> {
            Sounds.click(p);
            new ColorEditorMenu(label, get, v -> {
                set.accept(v);
                announce(p, label, ColorEditorMenu.hex(v));
            }, () -> reopen(p)).open(p);
        });
    }

    private void announce(Player player, String setting, String value) {
        String name = biome.displayName == null ? biome.id : biome.displayName;
        GeneratorEditorMenu.announceSet(player, "worldgen.biome-colors-menu.feedback.subject", name + " " + setting, value);
    }

    private static BiomeEffects.GrassColorModifier modifier(String name) {
        try {
            return BiomeEffects.GrassColorModifier.valueOf(name == null ? "NONE" : name.toUpperCase());
        } catch (IllegalArgumentException e) {
            return BiomeEffects.GrassColorModifier.NONE;
        }
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.custom("worldgen authoring is staff only, matching /worlds and /generators", AdminMode::isActive);
    }
}
