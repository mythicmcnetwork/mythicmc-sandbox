package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.menu.ConfirmMenu;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

public final class GeneratorMenu extends GeneratorEditorMenu {

    private static final String KEY = "worldgen.generator-menu.";
    private static final String SUBJECT = KEY + "feedback.subject";

    public GeneratorMenu(GeneratorStore store, WorldStore worlds, String genId) {
        super(t("title"), store, worlds, genId);
        int liveWorlds = worlds.worldsOfGenerator(genId).size();
        setItem(4, new ItemBuilder(Material.fromKey(Objects.requireNonNullElse(gen.iconKey, "minecraft:grass_block")))
                .name(Objects.requireNonNullElse(gen.themeColor, Style.SERVER) + Style.smallCaps(gen.name))
                .lore(Style.LORE + t("header-id") + gen.id,
                        Style.LORE + t("header-mode") + WorldsMenu.capitalize(gen.terrain.mode().name()),
                        Style.LORE + t("header-biomes") + gen.biomes.size())
                .build());
        Material dimensionIcon = Material.fromKey(Objects.requireNonNullElse(gen.iconKey, "minecraft:paper"));
        section(10, dimensionIcon, "#54b4f0", "dimension", "dimension", p -> new DimensionMenu(store, worlds, genId).open(p));
        section(12, Material.NOTE_BLOCK, "#c792ea", "noise-layers", "noise", p -> new NoiseLayersMenu(store, worlds, genId).open(p));
        section(14, Material.GRASS_BLOCK, "#7be05d", "terrain", "terrain", p -> new TerrainMenu(store, worlds, genId).open(p));
        section(16, Material.FLOWERING_AZALEA, "#fcca56", "biomes", "biomes", p -> new BiomesMenu(store, worlds, genId, 0).open(p));
        section(19, Material.BRICK, "#c79a6b", "surface-rules", "surface", p -> new SurfaceRulesMenu(store, worlds, genId).open(p));
        tile(25, Material.OAK_SAPLING, "#86d15a", t("features"),
                List.of(t("features-desc-1"), Strings.text(KEY + "features-desc-2", "count", gen.features.size())),
                t("click-edit"), clicked(p -> new FeaturesMenu(store, worlds, genId, 0).open(p)));
        tile(28, Material.FILLED_MAP, "#54b4f0", t("worlds"),
                List.of(t("worlds-desc-1"), Strings.text(KEY + "worlds-desc-2", "count", liveWorlds)),
                t("click-view"), clicked(p -> new GeneratorWorldsMenu(store, worlds, genId, 0).open(p)));
        tile(30, Material.NAME_TAG, "#c792ea", t("rename"), List.of(t("rename-desc")), t("rename-cta"),
                p -> editText(p, gen.name, t("sign-name"), name -> {
                    gen.name = name;
                    Msg.changed(p, Msg.SUCCESS, SUBJECT, KEY + "feedback.renamed", "name", MiniText.escape(name));
                }));
        tile(32, Material.ANVIL, "#54b4f0", t("apply"),
                List.of(Strings.text(KEY + "apply-desc-1", "count", liveWorlds), t("apply-desc-2"), t("apply-desc-3")),
                t("apply-cta"), clicked(this::applyLive));
        tile(34, Material.LAVA_BUCKET, Style.DESTRUCTIVE, t("delete"), List.of(t("delete-desc")), t("delete-cta"),
                clicked(this::confirmDelete));
        nav(t("back"), t("close"), p -> new GeneratorsMenu(store, worlds, 0).open(p));
    }

    @Override
    protected void reopen(Player player) {
        new GeneratorMenu(store, worlds, genId).open(player);
    }

    private static String t(String key) {
        return Strings.text(KEY + key);
    }

    private static Consumer<Player> clicked(Consumer<Player> then) {
        return p -> {
            Sounds.click(p);
            then.accept(p);
        };
    }

    /** One of the editor sections, described by "<desc>-desc-1" and "<desc>-desc-2". */
    private void section(int slot, Material icon, String color, String label, String desc, Consumer<Player> open) {
        tile(slot, icon, color, t(label), List.of(t(desc + "-desc-1"), t(desc + "-desc-2")), t("click-edit"),
                clicked(open));
    }

    private void applyLive(Player player) {
        int applied = worlds.applyLiveForGenerator(genId);
        Sounds.success(player);
        player.sendActionBar(Msg.plain(Msg.SUCCESS, Strings.text(KEY + "reloaded", "count", applied)));
        Msg.changed(player, Msg.SUCCESS, SUBJECT, KEY + "feedback.reloaded", "name", MiniText.escape(gen.name),
                "count", applied);
        reopen(player);
    }

    private void confirmDelete(Player player) {
        int using = worlds.worldsOfGenerator(genId).size();
        if (using > 0) {
            Sounds.fail(player);
            player.sendActionBar(Msg.plain(Msg.FAIL, Strings.text(KEY + "still-used", "count", using)));
            reopen(player);
            return;
        }
        ItemStack question = new ItemBuilder(Material.LAVA_BUCKET)
                .name(Style.DESTRUCTIVE + Style.smallCaps(Strings.text(KEY + "delete-name", "name", gen.name)))
                .lore(Style.LORE + t("cannot-undo")).build();
        new ConfirmMenu(t("delete"), question, p -> {
            if (store.delete(genId)) {
                Sounds.success(p);
                p.sendActionBar(Msg.plain(Msg.SUCCESS, t("deleted")));
                Msg.changed(p, Msg.WARN, SUBJECT, KEY + "feedback.deleted", "name", MiniText.escape(gen.name));
            } else {
                Sounds.fail(p);
            }
            new GeneratorsMenu(store, worlds, 0).open(p);
        }, this::reopen).open(player);
    }
}
