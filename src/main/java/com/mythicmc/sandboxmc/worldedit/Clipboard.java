package com.mythicmc.sandboxmc.worldedit;

import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;

/**
 * A captured cuboid of blocks relative to the player's standing position at {@code /copy}, so paste re-anchors where
 * they stand. Flat {@code dx*dy*dz} array; {@link #ox}/{@link #oy}/{@link #oz} are the min corner's offset from the
 * copy origin.
 */
public final class Clipboard {

    public final int dx;
    public final int dy;
    public final int dz;
    public final int ox;
    public final int oy;
    public final int oz;
    private final Block[] blocks;

    private Clipboard(int dx, int dy, int dz, int ox, int oy, int oz, Block[] blocks) {
        this.dx = dx;
        this.dy = dy;
        this.dz = dz;
        this.ox = ox;
        this.oy = oy;
        this.oz = oz;
        this.blocks = blocks;
    }

    public Block at(int i, int j, int k) {
        return blocks[(i * dy + j) * dz + k];
    }

    long volume() {
        return (long) dx * dy * dz;
    }

    /**
     * Rebuild from raw grid data; {@code blocks} must be {@code dx*dy*dz} long in the {@code (i*dy+j)*dz+k} order
     * {@link #at} uses.
     */
    public static Clipboard of(int dx, int dy, int dz, int ox, int oy, int oz, Block[] blocks) {
        return new Clipboard(dx, dy, dz, ox, oy, oz, blocks);
    }

    public static Clipboard capture(Instance instance, BlockVec min, BlockVec max, BlockVec origin) {
        int dx = max.blockX() - min.blockX() + 1;
        int dy = max.blockY() - min.blockY() + 1;
        int dz = max.blockZ() - min.blockZ() + 1;
        Block[] blocks = new Block[dx * dy * dz];
        for (int i = 0; i < dx; i++) {
            for (int j = 0; j < dy; j++) {
                for (int k = 0; k < dz; k++) {
                    blocks[(i * dy + j) * dz + k] =
                            com.mythicmc.sandboxmc.build.support.ChunkReads.block(instance, min.blockX() + i, min.blockY() + j, min.blockZ() + k);
                }
            }
        }
        return new Clipboard(dx, dy, dz,
                min.blockX() - origin.blockX(),
                min.blockY() - origin.blockY(),
                min.blockZ() - origin.blockZ(),
                blocks);
    }
}
