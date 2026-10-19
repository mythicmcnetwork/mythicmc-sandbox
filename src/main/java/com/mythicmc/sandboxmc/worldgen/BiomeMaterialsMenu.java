package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.menu.Editors;
import com.mythicmc.sandboxmc.menu.ItemBuilder;
import com.mythicmc.sandboxmc.menu.MaterialPickerMenu;
import com.mythicmc.sandboxmc.menu.Style;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.worldgen.gen.BiomeMaterials;
import com.mythicmc.sandboxmc.worldgen.gen.CustomBiome;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorDef;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

public final class BiomeMaterialsMenu extends GeneratorEditorMenu {

    private final GeneratorStore store;
    private final WorldStore worlds;
    private final String genId;
    private final CustomBiome biome;
    private final int backPage;

    public BiomeMaterialsMenu(GeneratorStore store, WorldStore worlds, String genId, CustomBiome biome, int backPage) {
        super(6, Style.TITLE + Style.smallCaps("materials"));
        this.store = store;
        this.worlds = worlds;
        this.genId = genId;
        this.biome = biome;
        this.backPage = backPage;
        build();
    }

    @Override
    protected void reopen(Player player) {
        new BiomeMaterialsMenu(store, worlds, genId, biome, backPage).open(player);
    }

    private void build() {
        GeneratorDef gen = store.get(genId);
        BiomeMaterials m = biome.materials;

        blockTile(11, "#7be05d", "surface", m.surface, key -> { m.surface = key; store.save(gen); });
        blockTile(13, "#c79a6b", "subsurface", m.subsurface, key -> { m.subsurface = key; store.save(gen); });
        blockTile(15, "#54b4f0", "underwater surface", m.underwaterSurface,
                key -> { m.underwaterSurface = key; store.save(gen); });

        valueTile(31, "minecraft:dirt", "#fcca56", "subsurface depth", String.valueOf(m.subsurfaceDepth),
                List.of("&7How many blocks of subsurface", "&7sit under the surface."),
                p -> Editors.promptInt(p, "subsurface depth", m.subsurfaceDepth, 0, 64, v -> {
                    m.subsurfaceDepth = v;
                    store.save(gen);
                }, () -> reopen(p)));

        setBack(new ItemBuilder(Material.fromKey("minecraft:arrow"))
                        .name(Style.NAV + Style.smallCaps("back to biome")).build(),
                p -> { Sounds.click(p); new BiomeMenu(store, worlds, genId, biome, backPage).open(p); });
        setClose(new ItemBuilder(Material.fromKey("minecraft:barrier"))
                .name(Style.DESTRUCTIVE + Style.smallCaps("close")).build(), Player::closeInventory);
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.custom("worldgen authoring is staff only, matching /worlds and /generators", AdminMode::isActive);
    }
}
