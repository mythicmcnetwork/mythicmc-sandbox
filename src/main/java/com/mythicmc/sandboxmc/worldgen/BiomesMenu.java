package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Strings;

import com.mythicmc.sandboxmc.menu.ColorEditorMenu;
import com.mythicmc.sandboxmc.menu.ConfirmMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.PaginatedMenu;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sign.SignInput;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.worldgen.gen.CustomBiome;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorDef;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class BiomesMenu extends PaginatedMenu<CustomBiome> {

    private static final int ROWS = 6;

    private final GeneratorStore store;
    private final WorldStore worlds;
    private final String genId;

    public BiomesMenu(GeneratorStore store, WorldStore worlds, String genId, int page) {
        super(ROWS, Style.TITLE + Style.smallCaps(Strings.text("worldgen.biomes-menu.title")), new ArrayList<>(store.get(genId).biomes), page);
        this.store = store;
        this.worlds = worlds;
        this.genId = genId;
    }

    @Override
    protected ItemStack render(CustomBiome biome, int globalIndex) {
        String color = ColorEditorMenu.hex(biome.style == null ? 0x91BD59 : biome.style.grass);
        return new ItemBuilder(Material.fromKey(biome.iconKey == null ? "minecraft:grass_block" : biome.iconKey))
                .name(color + Style.smallCaps(biome.displayName == null ? biome.id : biome.displayName))
                .lore(Style.LORE + Strings.text("worldgen.biomes-menu.id", "id", biome.id),
                        Style.LORE + Strings.text("worldgen.biomes-menu.temperature", "value", biome.temperature),
                        "",
                        Style.CTA + Style.smallCaps(Strings.text("worldgen.biomes-menu.click-edit")),
                        Style.LORE + Style.smallCaps(Strings.text("worldgen.biomes-menu.right-click")) + Strings.text("worldgen.biomes-menu.to-remove"))
                .build();
    }

    @Override
    protected void onClick(Player player, CustomBiome biome, int globalIndex) {
        Sounds.click(player);
        new BiomeMenu(store, worlds, genId, biome, page()).open(player);
    }

    @Override
    protected void onRightClick(Player player, CustomBiome biome, int globalIndex) {
        Sounds.click(player);
        ItemStack q = new ItemBuilder(Material.fromKey(biome.iconKey == null ? "minecraft:grass_block" : biome.iconKey))
                .name(Style.DESTRUCTIVE + Style.smallCaps(Strings.text("worldgen.biomes-menu.remove-name", "name", biome.displayName == null ? biome.id : biome.displayName)))
                .lore(Style.LORE + Strings.text("worldgen.biomes-menu.cannot-undo")).build();
        new ConfirmMenu(Strings.text("worldgen.biomes-menu.remove-biome-title"), q, p -> {
            GeneratorDef gen = store.get(genId);
            gen.biomes.remove(biome);
            store.save(gen);
            Sounds.success(p);
            Msg.changed(p, Msg.WARN, "worldgen.biomes-menu.feedback.subject",
                    "worldgen.biomes-menu.feedback.removed",
                    "name", MiniText.escape(biome.displayName == null ? biome.id : biome.displayName));
            new BiomesMenu(store, worlds, genId, 0).open(p);
        }, p -> new BiomesMenu(store, worlds, genId, page()).open(p)).open(player);
    }

    @Override
    protected void openPage(Player player, int targetPage) {
        new BiomesMenu(store, worlds, genId, targetPage).open(player);
    }

    @Override
    protected void onLayout(int placedOnThisPage) {
        if (placedOnThisPage < perPage()) {
            setButton(contentSlot(placedOnThisPage), new ItemBuilder(Material.fromKey("minecraft:nether_star"))
                    .name("#7be05d" + Style.smallCaps(Strings.text("worldgen.biomes-menu.add-biome")))
                    .lore(Style.LORE + Strings.text("worldgen.biomes-menu.copy-plains"),
                            Style.LORE + Strings.text("worldgen.biomes-menu.under-new-id"),
                            "",
                            Style.CTA + Style.smallCaps(Strings.text("worldgen.biomes-menu.click-add")))
                    .build(), this::addBiome);
        }
        setBack(new ItemBuilder(Material.fromKey("minecraft:arrow"))
                        .name(Style.NAV + Style.smallCaps(Strings.text("worldgen.biomes-menu.back"))).build(),
                p -> { Sounds.click(p); new GeneratorMenu(store, worlds, genId).open(p); });
    }

    private void addBiome(Player player) {
        Sounds.click(player);
        SignInput.open(player, List.of("", "↑ ↑ ↑ ↑ ↑", Style.smallCaps(Strings.text("worldgen.biomes-menu.sign-id")), ""), id -> {
            String slug = id == null ? "" : id.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]+", "_")
                    .replaceAll("^_+|_+$", "");
            if (slug.isEmpty()) {
                Sounds.fail(player);
                new BiomesMenu(store, worlds, genId, page()).open(player);
                return;
            }
            GeneratorDef gen = store.get(genId);
            CustomBiome biome = CustomBiome.defaultPlains();
            biome.id = slug;
            biome.displayName = capitalizeSlug(slug);
            gen.biomes.add(biome);
            store.save(gen);
            Sounds.success(player);
            player.sendActionBar(Msg.plain(Msg.SUCCESS, Strings.text("worldgen.biomes-menu.created", "id", slug)));
            Msg.changed(player, Msg.SUCCESS, "worldgen.biomes-menu.feedback.subject",
                    "worldgen.biomes-menu.feedback.created", "id", MiniText.escape(slug));
            new BiomeMenu(store, worlds, genId, biome, 0).open(player);
        });
    }

    private static String capitalizeSlug(String slug) {
        String spaced = slug.replace('_', ' ').trim();
        if (spaced.isEmpty()) {
            return slug;
        }
        return Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.custom(Strings.text("worldgen.biomes-menu.gate"), AdminMode::isActive);
    }
}
