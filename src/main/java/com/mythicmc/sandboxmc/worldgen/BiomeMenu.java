package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.menu.ColorEditorMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.worldgen.gen.CustomBiome;
import com.mythicmc.sandboxmc.worldgen.gen.GenContext;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;
import net.minestom.server.world.biome.Biome;

import java.util.List;
import java.util.Objects;

public final class BiomeMenu extends GeneratorEditorMenu {

    private final CustomBiome biome;
    private final int backPage;

    public BiomeMenu(GeneratorStore store, WorldStore worlds, String genId, CustomBiome biome, int backPage) {
        super("biome", store, worlds, genId);
        this.biome = biome;
        this.backPage = backPage;

        setItem(4, new ItemBuilder(Material.fromKey(biome.iconOr("minecraft:grass_block")))
                .name(ColorEditorMenu.hex(biome.grassColor()) + Style.smallCaps(biome.label()))
                .lore(Style.LORE + "Id: &f" + biome.id).build());
        tile(12, Material.DIRT, "#c79a6b", "materials",
                List.of("&7The blocks this biome lays:", "&7surface, subsurface, underwater."), "click to edit",
                p -> { Sounds.click(p); new BiomeMaterialsMenu(store, worlds, genId, biome, backPage).open(p); });
        tile(14, Material.LIME_DYE, "#7be05d", "colors",
                List.of("&7Grass, foliage, water and the", "&7sky/fog colours."), "click to edit",
                p -> { Sounds.click(p); new BiomeColorsMenu(store, worlds, genId, biome, backPage).open(p); });
        doubleTile(19, Material.BLAZE_POWDER, "#F55C5C", "temperature",
                List.of("&7Vanilla temperature (snow, water freeze)."), biome.temperature, -2.0, 2.0,
                (p, v) -> biome.temperature = v.floatValue());
        doubleTile(21, Material.WATER_BUCKET, "#54b4f0", "downfall", List.of("&7Vanilla humidity used for foliage tint."),
                biome.downfall, 0.0, 1.0, (p, v) -> biome.downfall = v.floatValue());
        toggleTile(23, "precipitation", biome.precipitation, () -> biome.precipitation = !biome.precipitation);
        pickTile(28, Material.SNOWBALL, "#c792ea", "temperature modifier",
                WorldsMenu.capitalize(Objects.requireNonNullElse(biome.temperatureModifier, "NONE")),
                List.of("&7FROZEN biases toward snow patches."), List.of(Biome.TemperatureModifier.values()),
                GenContext.enumOr(Biome.TemperatureModifier.class, biome.temperatureModifier,
                        Biome.TemperatureModifier.NONE),
                m -> WorldsMenu.capitalize(m.name()), m -> Material.SNOWBALL,
                (p, m) -> biome.temperatureModifier = m.name());
        tile(30, Material.NAME_TAG, "#c792ea", "rename", List.of("&7Change this biome's display name."),
                "click to rename", p -> editText(p, biome.displayName, "biome name", name -> biome.displayName = name));
        tile(32, Material.OAK_SIGN, "#54e0a0", "biome id",
                List.of("&7The lowercase slug used for", "&7decoration affinity. Current: &f" + biome.id),
                "click to change", p -> editSlug(p, biome.id, "biome id", id -> biome.id = id));
        nav("back to biomes", "close", p -> new BiomesMenu(store, worlds, genId, backPage).open(p));
    }

    @Override
    protected void reopen(Player player) {
        new BiomeMenu(store, worlds, genId, biome, backPage).open(player);
    }
}
