package com.mythicmc.sandboxmc.build.masks;

import com.mythicmc.sandboxmc.build.masks.impl.blocktype.BlockTypeMask;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskWorkCache;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.instance.block.Block;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlockTypeMaskTest {
    @Test
    void matchesByBlockTypeAndRejectsOtherTypes() {
        BlockTypeMask mask = new BlockTypeMask("block_type");
        BlockTypeMask.Data data = new BlockTypeMask.Data();
        data.setBlock(Block.OAK_STAIRS.withProperty("facing", "east"));

        Block.Getter getter = (_, _, _, _) -> Block.AIR;
        BlockVec pos = new BlockVec(0, 0, 0);

        assertTrue(mask.matches(
                MaskWorkCache.empty(),
                data,
                getter,
                pos,
                Block.OAK_STAIRS.withProperty("facing", "west")
        ));
        assertFalse(mask.matches(
                MaskWorkCache.empty(),
                data,
                getter,
                pos,
                Block.BIRCH_STAIRS.withProperty("facing", "east")
        ));
    }
}
