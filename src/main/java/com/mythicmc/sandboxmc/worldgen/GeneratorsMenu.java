package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.text.Strings;

import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.PaginatedMenu;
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
import java.util.Locale;
import java.util.UUID;

public final class GeneratorsMenu extends PaginatedMenu<GeneratorDef> {

    private static final int ROWS = 6;

    private final GeneratorStore store;
    private final WorldStore worlds;

    public GeneratorsMenu(GeneratorStore store, WorldStore worlds, int page) {
        super(ROWS, Style.TITLE + Style.smallCaps(Strings.text("worldgen.generators-menu.title")), new ArrayList<>(store.all()), page);
        this.store = store;
        this.worlds = worlds;
    }

    public static void openFor(Player player, GeneratorStore store, WorldStore worlds) {
        new GeneratorsMenu(store, worlds, 0).open(player);
    }

    @Override
    protected ItemStack render(GeneratorDef gen, int globalIndex) {
        String icon = gen.iconKey != null ? gen.iconKey : "minecraft:grass_block";
        String color = gen.themeColor != null ? gen.themeColor : Style.SERVER;
        List<String> lore = new ArrayList<>();
        for (String line : gen.description) {
            lore.add(Style.LORE + line);
        }
        lore.add("");
        lore.add(Strings.text("worldgen.generators-menu.mode-value", "mode", WorldsMenu.capitalize(gen.terrain.mode().name())));
        lore.add(Strings.text("worldgen.generators-menu.biomes-value", "count", gen.biomes.size()));
        lore.add(Strings.text("worldgen.generators-menu.worlds-value", "count", worlds.worldsOfGenerator(gen.id).size()));
        lore.add("");
        lore.add(Style.CTA + Style.smallCaps(Strings.text("worldgen.generators-menu.click-edit")));
        return new ItemBuilder(Material.fromKey(icon)).name(color + Style.smallCaps(gen.name)).lore(lore).build();
    }

    @Override
    protected void onClick(Player player, GeneratorDef gen, int globalIndex) {
        Sounds.click(player);
        new GeneratorMenu(store, worlds, gen.id).open(player);
    }

    @Override
    protected void openPage(Player player, int targetPage) {
        new GeneratorsMenu(store, worlds, targetPage).open(player);
    }

    @Override
    protected void onLayout(int placedOnThisPage) {
        if (placedOnThisPage < perPage()) {
            setButton(contentSlot(placedOnThisPage), new ItemBuilder(Material.fromKey("minecraft:nether_star"))
                    .name("#7be05d" + Style.smallCaps(Strings.text("worldgen.generators-menu.new-generator")))
                    .lore(Style.LORE + Strings.text("worldgen.generators-menu.copy-template"),
                            Style.LORE + Strings.text("worldgen.generators-menu.start-authoring"),
                            "",
                            Style.CTA + Style.smallCaps(Strings.text("worldgen.generators-menu.click-create")))
                    .build(), this::createNew);
        }
    }

    private void createNew(Player player) {
        if (!AdminMode.isActive(player.getUuid())) {
            Sounds.fail(player);
            player.sendActionBar(Msg.plain(Msg.WARN, Strings.text("worldgen.generators-menu.admin-required")));
            return;
        }
        Sounds.click(player);
        SignInput.open(player, List.of("", "↑ ↑ ↑ ↑ ↑", Style.smallCaps(Strings.text("worldgen.generators-menu.sign-name")), ""), name -> {
            String trimmed = name == null ? "" : name.trim();
            if (trimmed.isEmpty()) {
                Sounds.fail(player);
                new GeneratorsMenu(store, worlds, page()).open(player);
                return;
            }
            GeneratorDef gen = store.defaultGenerator().copy();
            gen.id = uniqueId(trimmed);
            gen.name = trimmed;
            gen.createdMillis = System.currentTimeMillis();
            store.save(gen);
            Sounds.success(player);
            player.sendActionBar(Msg.plain(Msg.SUCCESS, Strings.text("worldgen.generators-menu.created", "name", trimmed)));
            Msg.changed(player, Msg.SUCCESS, "worldgen.generators-menu.feedback.subject",
                    "worldgen.generators-menu.feedback.created", "name", MiniText.escape(trimmed));
            new GeneratorMenu(store, worlds, gen.id).open(player);
        });
    }

    private String uniqueId(String name) {
        String base = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
        if (base.isEmpty()) {
            base = "gen_" + UUID.randomUUID().toString().substring(0, 6);
        }
        if (!store.has(base)) {
            return base;
        }
        for (int i = 2; i < 1000; i++) {
            String candidate = base + "_" + i;
            if (!store.has(candidate)) {
                return candidate;
            }
        }
        return base + "_" + UUID.randomUUID().toString().substring(0, 6);
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.custom(Strings.text("worldgen.generators-menu.gate"), AdminMode::isActive);
    }
}
