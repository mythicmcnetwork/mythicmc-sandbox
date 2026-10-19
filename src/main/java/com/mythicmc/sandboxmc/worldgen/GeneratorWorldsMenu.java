package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.text.Strings;

import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.PaginatedMenu;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import com.mythicmc.sandboxmc.worldgen.gen.WorldInstance;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.ArrayList;

public final class GeneratorWorldsMenu extends PaginatedMenu<WorldInstance> {

    private static final int ROWS = 6;

    private final GeneratorStore store;
    private final WorldStore worlds;
    private final String genId;

    public GeneratorWorldsMenu(GeneratorStore store, WorldStore worlds, String genId, int page) {
        super(ROWS, Style.TITLE + Style.smallCaps(Strings.text("worldgen.generator-worlds-menu.title")),
                new ArrayList<>(worlds.worldsOfGenerator(genId)), page);
        this.store = store;
        this.worlds = worlds;
        this.genId = genId;
    }

    @Override
    protected ItemStack render(WorldInstance world, int globalIndex) {
        return new ItemBuilder(Material.fromKey("minecraft:filled_map"))
                .name("#54b4f0" + Style.smallCaps(WorldsMenu.displayName(world)))
                .lore(Style.LORE + Strings.text("worldgen.generator-worlds-menu.seed", "seed", world.seed),
                        Style.LORE + Strings.text("worldgen.generator-worlds-menu.decorations", "count", world.decorations.size()),
                        "",
                        Style.CTA + Style.smallCaps(Strings.text("worldgen.generator-worlds-menu.click-manage")))
                .build();
    }

    @Override
    protected void onClick(Player player, WorldInstance world, int globalIndex) {
        Sounds.click(player);
        new WorldManageMenu(worlds, world.id, new WorldsMenu(worlds, player)).open(player);
    }

    @Override
    protected void openPage(Player player, int targetPage) {
        new GeneratorWorldsMenu(store, worlds, genId, targetPage).open(player);
    }

    @Override
    protected void onLayout(int placedOnThisPage) {
        if (placedOnThisPage == 0) {
            setItem(contentSlot(0), new ItemBuilder(Material.fromKey("minecraft:barrier"))
                    .name(Style.SOON + Style.smallCaps(Strings.text("worldgen.generator-worlds-menu.none")))
                    .lore(Style.LORE + Strings.text("worldgen.generator-worlds-menu.no-world"),
                            Style.LORE + Strings.text("worldgen.generator-worlds-menu.create-world"))
                    .build());
        }
        setBack(new ItemBuilder(Material.fromKey("minecraft:arrow"))
                        .name(Style.NAV + Style.smallCaps(Strings.text("worldgen.generator-worlds-menu.back"))).build(),
                p -> { Sounds.click(p); new GeneratorMenu(store, worlds, genId).open(p); });
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.custom(Strings.text("worldgen.generator-worlds-menu.gate"), AdminMode::isActive);
    }
}
