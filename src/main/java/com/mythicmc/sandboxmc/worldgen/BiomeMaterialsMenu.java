package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.worldgen.gen.BiomeMaterials;
import com.mythicmc.sandboxmc.worldgen.gen.CustomBiome;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorStore;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

public final class BiomeMaterialsMenu extends GeneratorEditorMenu {

    private final CustomBiome biome;
    private final int backPage;

    public BiomeMaterialsMenu(GeneratorStore store, WorldStore worlds, String genId, CustomBiome biome, int backPage) {
        super("materials", store, worlds, genId);
        this.biome = biome;
        this.backPage = backPage;
        BiomeMaterials m = biome.materials;
        blockTile(11, "#7be05d", "surface", m.surface, key -> m.surface = key);
        blockTile(13, "#c79a6b", "subsurface", m.subsurface, key -> m.subsurface = key);
        blockTile(15, "#54b4f0", "underwater surface", m.underwaterSurface, key -> m.underwaterSurface = key);
        intTile(31, Material.DIRT, "#fcca56", "subsurface depth",
                List.of("&7How many blocks of subsurface", "&7sit under the surface."), m.subsurfaceDepth, 0, 64,
                (p, v) -> m.subsurfaceDepth = v);
        nav("back to biome", "close", p -> new BiomeMenu(store, worlds, genId, biome, backPage).open(p));
    }

    @Override
    protected void reopen(Player player) {
        new BiomeMaterialsMenu(store, worlds, genId, biome, backPage).open(player);
    }
}
