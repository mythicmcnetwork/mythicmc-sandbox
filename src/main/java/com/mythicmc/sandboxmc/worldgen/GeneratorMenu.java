package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Strings;

import com.mythicmc.sandboxmc.menu.ConfirmMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.Menu;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sign.SignInput;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorDef;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class GeneratorMenu extends Menu {

    private final GeneratorStore store;
    private final WorldStore worlds;
    private final String genId;

    public GeneratorMenu(GeneratorStore store, WorldStore worlds, String genId) {
        super(6, Style.TITLE + Style.smallCaps(Strings.text("worldgen.generator-menu.title")));
        this.store = store;
        this.worlds = worlds;
        this.genId = genId;
        build();
    }

    private void reopen(Player player) {
        new GeneratorMenu(store, worlds, genId).open(player);
    }

    private void build() {
        GeneratorDef gen = store.get(genId);

        setItem(4, header(gen));

        tile(10, gen.iconKey, "#54b4f0", Strings.text("worldgen.generator-menu.dimension"),
                List.of(Strings.text("worldgen.generator-menu.dimension-desc-1"), Strings.text("worldgen.generator-menu.dimension-desc-2")), Strings.text("worldgen.generator-menu.click-edit"),
                p -> { Sounds.click(p); new DimensionMenu(store, worlds, genId).open(p); });

        tile(12, "minecraft:note_block", "#c792ea", Strings.text("worldgen.generator-menu.noise-layers"),
                List.of(Strings.text("worldgen.generator-menu.noise-desc-1"), Strings.text("worldgen.generator-menu.noise-desc-2")), Strings.text("worldgen.generator-menu.click-edit"),
                p -> { Sounds.click(p); new NoiseLayersMenu(store, worlds, genId).open(p); });

        tile(14, "minecraft:grass_block", "#7be05d", Strings.text("worldgen.generator-menu.terrain"),
                List.of(Strings.text("worldgen.generator-menu.terrain-desc-1"), Strings.text("worldgen.generator-menu.terrain-desc-2")), Strings.text("worldgen.generator-menu.click-edit"),
                p -> { Sounds.click(p); new TerrainMenu(store, worlds, genId).open(p); });

        tile(16, "minecraft:flowering_azalea", "#fcca56", Strings.text("worldgen.generator-menu.biomes"),
                List.of(Strings.text("worldgen.generator-menu.biomes-desc-1"), Strings.text("worldgen.generator-menu.biomes-desc-2")), Strings.text("worldgen.generator-menu.click-edit"),
                p -> { Sounds.click(p); new BiomesMenu(store, worlds, genId, 0).open(p); });

        tile(19, "minecraft:brick", "#c79a6b", Strings.text("worldgen.generator-menu.surface-rules"),
                List.of(Strings.text("worldgen.generator-menu.surface-desc-1"), Strings.text("worldgen.generator-menu.surface-desc-2")), Strings.text("worldgen.generator-menu.click-edit"),
                p -> { Sounds.click(p); new SurfaceRulesMenu(store, worlds, genId).open(p); });

        tile(25, "minecraft:oak_sapling", "#86d15a", Strings.text("worldgen.generator-menu.features"),
                List.of(Strings.text("worldgen.generator-menu.features-desc-1"),
                        Strings.text("worldgen.generator-menu.features-desc-2", "count", gen.features.size())), Strings.text("worldgen.generator-menu.click-edit"),
                p -> { Sounds.click(p); new FeaturesMenu(store, worlds, genId, 0).open(p); });

        tile(28, "minecraft:filled_map", "#54b4f0", Strings.text("worldgen.generator-menu.worlds"),
                List.of(Strings.text("worldgen.generator-menu.worlds-desc-1"),
                        Strings.text("worldgen.generator-menu.worlds-desc-2", "count", worlds.worldsOfGenerator(genId).size())), Strings.text("worldgen.generator-menu.click-view"),
                p -> { Sounds.click(p); new GeneratorWorldsMenu(store, worlds, genId, 0).open(p); });

        tile(30, "minecraft:name_tag", "#c792ea", Strings.text("worldgen.generator-menu.rename"),
                List.of(Strings.text("worldgen.generator-menu.rename-desc")), Strings.text("worldgen.generator-menu.rename-cta"),
                this::rename);

        int liveWorlds = worlds.worldsOfGenerator(genId).size();
        tile(32, "minecraft:anvil", "#54b4f0", Strings.text("worldgen.generator-menu.apply"),
                List.of(Strings.text("worldgen.generator-menu.apply-desc-1", "count", liveWorlds),
                        Strings.text("worldgen.generator-menu.apply-desc-2"),
                        Strings.text("worldgen.generator-menu.apply-desc-3")), Strings.text("worldgen.generator-menu.apply-cta"),
                p -> {
                    Sounds.click(p);
                    int applied = worlds.applyLiveForGenerator(genId);
                    Sounds.success(p);
                    p.sendActionBar(Msg.plain(Msg.SUCCESS, Strings.text("worldgen.generator-menu.reloaded", "count", applied)));
                    Msg.changed(p, Msg.SUCCESS, "worldgen.generator-menu.feedback.subject",
                            "worldgen.generator-menu.feedback.reloaded", "name", MiniText.escape(gen.name), "count", applied);
                    reopen(p);
                });

        tile(34, "minecraft:lava_bucket", Style.DESTRUCTIVE, Strings.text("worldgen.generator-menu.delete"),
                List.of(Strings.text("worldgen.generator-menu.delete-desc")), Strings.text("worldgen.generator-menu.delete-cta"),
                p -> confirmDelete(p, gen));

        setBack(new ItemBuilder(Material.fromKey("minecraft:arrow"))
                        .name(Style.NAV + Style.smallCaps(Strings.text("worldgen.generator-menu.back"))).build(),
                p -> { Sounds.click(p); new GeneratorsMenu(store, worlds, 0).open(p); });
        setClose(new ItemBuilder(Material.fromKey("minecraft:barrier"))
                .name(Style.DESTRUCTIVE + Style.smallCaps(Strings.text("worldgen.generator-menu.close"))).build(), Player::closeInventory);
    }

    private ItemStack header(GeneratorDef gen) {
        String color = gen.themeColor != null ? gen.themeColor : Style.SERVER;
        List<String> lore = new ArrayList<>();
        lore.add(Style.LORE + Strings.text("worldgen.generator-menu.header-id") + gen.id);
        lore.add(Style.LORE + Strings.text("worldgen.generator-menu.header-mode") + WorldsMenu.capitalize(gen.terrain.mode().name()));
        lore.add(Style.LORE + Strings.text("worldgen.generator-menu.header-biomes") + gen.biomes.size());
        return new ItemBuilder(Material.fromKey(gen.iconKey == null ? "minecraft:grass_block" : gen.iconKey))
                .name(color + Style.smallCaps(gen.name)).lore(lore).build();
    }

    private void rename(Player player) {
        Sounds.click(player);
        GeneratorDef gen = store.get(genId);
        SignInput.open(player, List.of(gen.name == null ? "" : gen.name, "↑ ↑ ↑ ↑ ↑",
                Style.smallCaps(Strings.text("worldgen.generator-menu.sign-name")), ""), name -> {
            String trimmed = name == null ? "" : name.trim();
            if (trimmed.isEmpty()) {
                Sounds.fail(player);
            } else {
                gen.name = trimmed;
                store.save(gen);
                Sounds.success(player);
                Msg.changed(player, Msg.SUCCESS, "worldgen.generator-menu.feedback.subject",
                        "worldgen.generator-menu.feedback.renamed", "name", MiniText.escape(trimmed));
            }
            reopen(player);
        });
    }

    private void confirmDelete(Player player, GeneratorDef gen) {
        Sounds.click(player);
        int using = worlds.worldsOfGenerator(genId).size();
        if (using > 0) {
            Sounds.fail(player);
            player.sendActionBar(Msg.plain(Msg.FAIL, Strings.text("worldgen.generator-menu.still-used", "count", using)));
            reopen(player);
            return;
        }
        ItemStack q = new ItemBuilder(Material.fromKey("minecraft:lava_bucket"))
                .name(Style.DESTRUCTIVE + Style.smallCaps(Strings.text("worldgen.generator-menu.delete-name", "name", gen.name)))
                .lore(Style.LORE + Strings.text("worldgen.generator-menu.cannot-undo")).build();
        new ConfirmMenu(Strings.text("worldgen.generator-menu.delete"), q, p -> {
            if (store.delete(genId)) {
                Sounds.success(p);
                p.sendActionBar(Msg.plain(Msg.SUCCESS, Strings.text("worldgen.generator-menu.deleted")));
                Msg.changed(p, Msg.WARN, "worldgen.generator-menu.feedback.subject",
                        "worldgen.generator-menu.feedback.deleted", "name", MiniText.escape(gen.name));
            } else {
                Sounds.fail(p);
            }
            new GeneratorsMenu(store, worlds, 0).open(p);
        }, this::reopen).open(player);
    }

    private void tile(int slot, String materialKey, String color, String label, List<String> description,
                      String cta, Consumer<Player> handler) {
        List<String> lore = new ArrayList<>(description);
        lore.add("");
        lore.add(Style.CTA + Style.smallCaps(cta));
        setButton(slot, new ItemBuilder(Material.fromKey(materialKey == null ? "minecraft:paper" : materialKey))
                .name(color + Style.smallCaps(label)).lore(lore).build(), handler);
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.custom(Strings.text("worldgen.generator-menu.gate"), AdminMode::isActive);
    }
}
