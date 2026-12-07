package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.menu.ColorEditorMenu;
import com.mythicmc.sandboxmc.menu.EnumPickerMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.worldgen.gen.BiomeStyle;
import com.mythicmc.sandboxmc.worldgen.gen.CustomBiome;
import com.mythicmc.sandboxmc.worldgen.gen.GenContext;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import net.minestom.server.color.Color;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;
import net.minestom.server.world.biome.BiomeEffects;

import java.util.List;
import java.util.Objects;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** Players rejoin a world to see new biome colours. */
public final class BiomeColorsMenu extends GeneratorEditorMenu {

    private final CustomBiome biome;
    private final int backPage;

    public BiomeColorsMenu(GeneratorStore store, WorldStore worlds, String genId, CustomBiome biome, int backPage) {
        super("colors", store, worlds, genId);
        this.biome = biome;
        this.backPage = backPage;
        BiomeStyle s = biome.style;
        swatch(10, "grass color", () -> s.grass, v -> s.grass = v);
        swatch(11, "foliage color", () -> s.foliage, v -> s.foliage = v);
        swatch(12, "dry foliage color", () -> s.dryFoliage, v -> s.dryFoliage = v);
        swatch(13, "water color", () -> s.water, v -> s.water = v);
        swatch(14, "sky color", () -> s.sky, v -> s.sky = v);
        swatch(15, "fog color", () -> s.fog, v -> s.fog = v);
        swatch(16, "water fog color", () -> s.waterFog, v -> s.waterFog = v);
        tile(31, Material.FERN, "#7be05d", "grass color modifier",
                List.of(Style.LORE + "Current: &f"
                                + WorldsMenu.capitalize(Objects.requireNonNullElse(s.grassColorModifier, "NONE")),
                        Style.LORE + "DARK_FOREST darkens, SWAMP recolours."),
                "click to change", p -> {
                    Sounds.click(p);
                    new EnumPickerMenu<>("grass modifier", List.of(BiomeEffects.GrassColorModifier.values()), 0,
                            GenContext.enumOr(BiomeEffects.GrassColorModifier.class, s.grassColorModifier,
                                    BiomeEffects.GrassColorModifier.NONE),
                            m -> WorldsMenu.capitalize(m.name()), m -> Material.FERN, (pl, m) -> {
                                s.grassColorModifier = m.name();
                                store.save(gen);
                                announce(pl, "grass color modifier", WorldsMenu.capitalize(m.name()));
                                reopen(pl);
                            }, this::reopen).open(p);
                });
        nav("back to biome", "close", p -> new BiomeMenu(store, worlds, genId, biome, backPage).open(p));
    }

    @Override
    protected void reopen(Player player) {
        new BiomeColorsMenu(store, worlds, genId, biome, backPage).open(player);
    }

    private void swatch(int slot, String label, IntSupplier get, IntConsumer set) {
        int rgb = get.getAsInt() & 0xFFFFFF;
        setButton(slot, new ItemBuilder(Material.LEATHER_CHESTPLATE)
                .name("&f" + Style.smallCaps(label))
                .lore(Style.LORE + "Current: &f" + ColorEditorMenu.hex(rgb), "", Style.CTA + Style.smallCaps("click to recolour"))
                .build()
                .with(DataComponents.DYED_COLOR, new Color(rgb)), p -> {
            Sounds.click(p);
            new ColorEditorMenu(label, get, v -> {
                set.accept(v);
                store.save(gen);
                announce(p, label, ColorEditorMenu.hex(v));
            }, () -> reopen(p)).open(p);
        });
    }

    private void announce(Player player, String setting, String value) {
        announceSet(player, "worldgen.biome-colors-menu.feedback.subject", biome.label() + " " + setting, value);
    }
}
