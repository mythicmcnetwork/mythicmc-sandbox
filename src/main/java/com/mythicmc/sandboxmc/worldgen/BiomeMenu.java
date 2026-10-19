package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.menu.Editors;
import com.mythicmc.sandboxmc.menu.EnumPickerMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sign.SignInput;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.worldgen.gen.CustomBiome;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorDef;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.world.biome.Biome;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public final class BiomeMenu extends GeneratorEditorMenu {

    private final GeneratorStore store;
    private final WorldStore worlds;
    private final String genId;
    private final CustomBiome biome;
    private final int backPage;

    public BiomeMenu(GeneratorStore store, WorldStore worlds, String genId, CustomBiome biome, int backPage) {
        super(6, Style.TITLE + Style.smallCaps("biome"));
        this.store = store;
        this.worlds = worlds;
        this.genId = genId;
        this.biome = biome;
        this.backPage = backPage;
        build();
    }

    @Override
    protected void reopen(Player player) {
        new BiomeMenu(store, worlds, genId, biome, backPage).open(player);
    }

    private void build() {
        GeneratorDef gen = store.get(genId);

        setItem(4, header());

        tile(12, "minecraft:dirt", "#c79a6b", "materials",
                List.of("&7The blocks this biome lays:", "&7surface, subsurface, underwater."), "click to edit",
                p -> { Sounds.click(p); new BiomeMaterialsMenu(store, worlds, genId, biome, backPage).open(p); });

        tile(14, "minecraft:lime_dye", "#7be05d", "colors",
                List.of("&7Grass, foliage, water and the", "&7sky/fog colours."), "click to edit",
                p -> { Sounds.click(p); new BiomeColorsMenu(store, worlds, genId, biome, backPage).open(p); });

        valueTile(19, "minecraft:blaze_powder", "#F55C5C", "temperature", String.valueOf(biome.temperature),
                List.of("&7Vanilla temperature (snow, water freeze)."),
                p -> Editors.promptDouble(p, "temperature", biome.temperature, -2.0, 2.0, v -> {
                    biome.temperature = (float) v;
                    store.save(gen);
                }, () -> reopen(p)));

        valueTile(21, "minecraft:water_bucket", "#54b4f0", "downfall", String.valueOf(biome.downfall),
                List.of("&7Vanilla humidity used for foliage tint."),
                p -> Editors.promptDouble(p, "downfall", biome.downfall, 0.0, 1.0, v -> {
                    biome.downfall = (float) v;
                    store.save(gen);
                }, () -> reopen(p)));

        toggleTile(23, "precipitation", biome.precipitation, p -> {
            biome.precipitation = !biome.precipitation;
            store.save(gen);
            reopen(p);
        });

        valueTile(28, "minecraft:snowball", "#c792ea", "temperature modifier",
                WorldsMenu.capitalize(biome.temperatureModifier == null ? "NONE" : biome.temperatureModifier),
                List.of("&7FROZEN biases toward snow patches."),
                p -> {
                    Sounds.click(p);
                    new EnumPickerMenu<>("temperature modifier", List.of(Biome.TemperatureModifier.values()), 0,
                            tempMod(biome.temperatureModifier), m -> WorldsMenu.capitalize(m.name()),
                            m -> Material.fromKey("minecraft:snowball"),
                            (pl, m) -> { biome.temperatureModifier = m.name(); store.save(gen); reopen(pl); },
                            this::reopen).open(p);
                });

        tile(30, "minecraft:name_tag", "#c792ea", "rename",
                List.of("&7Change this biome's display name."), "click to rename",
                p -> rename(p, gen));

        tile(32, "minecraft:oak_sign", "#54e0a0", "biome id",
                List.of("&7The lowercase slug used for", "&7decoration affinity. Current: &f" + biome.id), "click to change",
                p -> editId(p, gen));

        setBack(new ItemBuilder(Material.fromKey("minecraft:arrow"))
                        .name(Style.NAV + Style.smallCaps("back to biomes")).build(),
                p -> { Sounds.click(p); new BiomesMenu(store, worlds, genId, backPage).open(p); });
        setClose(new ItemBuilder(Material.fromKey("minecraft:barrier"))
                .name(Style.DESTRUCTIVE + Style.smallCaps("close")).build(), Player::closeInventory);
    }

    private ItemStack header() {
        String color = com.mythicmc.sandboxmc.menu.ColorEditorMenu.hex(biome.style == null ? 0x91BD59 : biome.style.grass);
        return new ItemBuilder(Material.fromKey(biome.iconKey == null ? "minecraft:grass_block" : biome.iconKey))
                .name(color + Style.smallCaps(biome.displayName == null ? biome.id : biome.displayName))
                .lore(Style.LORE + "Id: &f" + biome.id).build();
    }

    private static Biome.TemperatureModifier tempMod(String name) {
        try {
            return Biome.TemperatureModifier.valueOf(name == null ? "NONE" : name.toUpperCase());
        } catch (IllegalArgumentException e) {
            return Biome.TemperatureModifier.NONE;
        }
    }

    private void rename(Player player, GeneratorDef gen) {
        Sounds.click(player);
        SignInput.open(player, List.of(biome.displayName == null ? "" : biome.displayName, "↑ ↑ ↑ ↑ ↑",
                Style.smallCaps("biome name"), ""), name -> {
            String trimmed = name == null ? "" : name.trim();
            if (trimmed.isEmpty()) {
                Sounds.fail(player);
            } else {
                biome.displayName = trimmed;
                store.save(gen);
                Sounds.success(player);
            }
            reopen(player);
        });
    }

    private void editId(Player player, GeneratorDef gen) {
        Sounds.click(player);
        SignInput.open(player, List.of(biome.id == null ? "" : biome.id, "↑ ↑ ↑ ↑ ↑",
                Style.smallCaps("biome id"), ""), id -> {
            String slug = id == null ? "" : id.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]+", "_")
                    .replaceAll("^_+|_+$", "");
            if (slug.isEmpty()) {
                Sounds.fail(player);
            } else {
                biome.id = slug;
                store.save(gen);
                Sounds.success(player);
            }
            reopen(player);
        });
    }

    private void tile(int slot, String materialKey, String color, String label, List<String> description,
                      String cta, Consumer<Player> handler) {
        List<String> lore = new ArrayList<>(description);
        lore.add("");
        lore.add(Style.CTA + Style.smallCaps(cta));
        setButton(slot, new ItemBuilder(Material.fromKey(materialKey))
                .name(color + Style.smallCaps(label)).lore(lore).build(), handler);
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.custom("worldgen authoring is staff only, matching /worlds and /generators", AdminMode::isActive);
    }
}
