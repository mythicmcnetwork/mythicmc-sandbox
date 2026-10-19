package com.mythicmc.sandboxmc.worldgen;

import java.util.List;

/**
 * The largest footprint bounds the cross-chunk neighbour scan: generating a chunk must look that many chunks out for
 * decorations reaching in. Each decoration uses its own manifest.placement (no per-world overrides yet). Build with
 * the single-argument constructor; maxBlockRadius is derived.
 */
public record DecorationSet(List<Decoration> decorations, int maxBlockRadius) {

    public DecorationSet {
        decorations = List.copyOf(decorations);
    }

    public DecorationSet(List<Decoration> decorations) {
        this(decorations, maxRadiusOf(decorations));
    }

    private static int maxRadiusOf(List<Decoration> decorations) {
        int radius = 0;
        for (Decoration decoration : decorations) {
            radius = Math.max(radius, Math.max(decoration.manifest.dx, decoration.manifest.dz));
        }
        return radius;
    }

    public boolean isEmpty() {
        return decorations.isEmpty();
    }

    public int radiusChunks() {
        return (maxBlockRadius + 15) / 16;
    }
}
