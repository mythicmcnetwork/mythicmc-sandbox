package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.worldgen.gen.GenContext;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.generator.GenerationUnit;
import net.minestom.server.instance.generator.Generator;

/**
 * Only block generation lives here: decoration entities are spawned by the world's chunk-load realize step (a
 * generator cannot spawn entities).
 */
public final class SandboxWorldGenerator implements Generator {

    private final TerrainGenerator terrain;
    private final ScatterEngine scatter;
    private final WorldDiffStore diffs;

    public SandboxWorldGenerator(GenContext ctx, ScatterEngine scatter, WorldDiffStore diffs) {
        this.terrain = new TerrainGenerator(ctx);
        this.scatter = scatter;
        this.diffs = diffs;
    }

    @Override
    public void generate(GenerationUnit unit) {
        terrain.generate(unit);
        Point start = unit.absoluteStart();
        Point end = unit.absoluteEnd();
        int cxMin = start.blockX() >> 4;
        int cxMax = (end.blockX() - 1) >> 4;
        int czMin = start.blockZ() >> 4;
        int czMax = (end.blockZ() - 1) >> 4;
        for (int cx = cxMin; cx <= cxMax; cx++) {
            for (int cz = czMin; cz <= czMax; cz++) {
                decorateInto(unit.modifier(), cx, cz);
            }
        }
    }

    public void decorateInto(Block.Setter target, int chunkX, int chunkZ) {
        if (scatter != null) {
            for (DecorationPlacement placement : scatter.placementsAffecting(chunkX, chunkZ)) {
                DecorationStamp.stampChunk(target, placement, chunkX, chunkZ);
            }
        }
        if (diffs != null) {
            diffs.applyTo(target, chunkX, chunkZ);
        }
    }
}
