package com.mythicmc.sandboxmc.worldgen.gen;

import net.minestom.server.instance.block.Block;

import java.util.HashMap;
import java.util.Map;

/**
 * Records placed blocks so the pure carve/scatter passes run without an instance; map equality is the
 * determinism assertion.
 */
final class RecordingSetter implements Block.Setter {

    final Map<Long, Block> placed = new HashMap<>();

    @Override
    public void setBlock(int x, int y, int z, Block block) {
        placed.put(key(x, y, z), block);
    }

    static long key(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
    }
}
