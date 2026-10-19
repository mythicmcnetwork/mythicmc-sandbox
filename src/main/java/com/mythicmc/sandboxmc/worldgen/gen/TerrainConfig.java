package com.mythicmc.sandboxmc.worldgen.gen;

import net.minestom.server.instance.block.Block;

import java.util.ArrayList;
import java.util.List;

public final class TerrainConfig {

    public String mode = "LAND";

    public Spline continentToHeight = Spline.of(-1.0, -24.0, -0.2, -4.0, 0.3, 18.0, 1.0, 56.0);
    public int baseY = 63;
    public double erosionInfluence = -16.0;
    public double weirdnessJaggedness = 10.0;
    public double detailAmplitude = 8.0;
    public int minHeight = 2;
    public boolean use3dDensity = false;
    public double densityBias = 0.0;

    // FLAT layers, bottom-up, each "namespaced:key:count". Laid from the world floor.
    public List<String> flatLayers = new ArrayList<>(List.of(
            "minecraft:bedrock:1", "minecraft:dirt:3", "minecraft:grass_block:1"));

    public String platformBlock = "minecraft:grass_block";
    public int platformRadius = 12;

    public TerrainConfig() {
    }

    /** Deep copy: sharing it would make editing a copy change the default's terrain, saved to disk. */
    public TerrainConfig copy() {
        TerrainConfig c = new TerrainConfig();
        c.mode = mode;
        c.continentToHeight = continentToHeight == null ? null : continentToHeight.copy();
        c.baseY = baseY;
        c.erosionInfluence = erosionInfluence;
        c.weirdnessJaggedness = weirdnessJaggedness;
        c.detailAmplitude = detailAmplitude;
        c.minHeight = minHeight;
        c.use3dDensity = use3dDensity;
        c.densityBias = densityBias;
        c.flatLayers = new ArrayList<>(flatLayers);
        c.platformBlock = platformBlock;
        c.platformRadius = platformRadius;
        return c;
    }

    public WorldMode mode() {
        return WorldMode.byName(mode);
    }

    public Block platformBlockResolved() {
        if (platformBlock == null) {
            return Block.GRASS_BLOCK;
        }
        Block resolved = Block.fromKey(platformBlock);
        return resolved == null ? Block.GRASS_BLOCK : resolved;
    }

    public List<Layer> layers() {
        List<Layer> out = new ArrayList<>();
        if (flatLayers == null) {
            return out;
        }
        for (String raw : flatLayers) {
            if (raw == null) {
                continue;
            }
            int lastColon = raw.lastIndexOf(':');
            if (lastColon <= 0) {
                continue;
            }
            String key = raw.substring(0, lastColon);
            int count;
            try {
                count = Integer.parseInt(raw.substring(lastColon + 1).trim());
            } catch (NumberFormatException e) {
                continue;
            }
            Block block = Block.fromKey(key);
            if (block != null && count > 0) {
                out.add(new Layer(block, count));
            }
        }
        return out;
    }

    public int flatThickness() {
        int total = 0;
        for (Layer layer : layers()) {
            total += layer.count();
        }
        return total;
    }

    public record Layer(Block block, int count) {
    }
}
