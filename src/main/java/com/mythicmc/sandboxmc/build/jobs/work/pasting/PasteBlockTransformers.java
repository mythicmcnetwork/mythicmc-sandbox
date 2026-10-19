package com.mythicmc.sandboxmc.build.jobs.work.pasting;

import com.mythicmc.sandboxmc.build.blocks.transforms.BlockTransformer;
import com.mythicmc.sandboxmc.build.blocks.transforms.impl.AxisTransformer;
import com.mythicmc.sandboxmc.build.blocks.transforms.impl.CrafterTransformer;
import com.mythicmc.sandboxmc.build.blocks.transforms.impl.FacingTransformer;
import com.mythicmc.sandboxmc.build.blocks.transforms.impl.HopperTransformer;
import net.minestom.server.instance.block.Block;

import java.util.Set;

/**
 * Resolves the {@link BlockTransformer} that rotates or flips a block's placement properties when "Transform
 * Properties" is on. Keyed off the block's own property set (axis, orientation, horizontal facing); blocks
 * with no match return null and paste unchanged.
 */
public final class PasteBlockTransformers {
    private static final AxisTransformer AXIS = new AxisTransformer();
    private static final CrafterTransformer CRAFTER = new CrafterTransformer();
    private static final HopperTransformer HOPPER = new HopperTransformer();
    private static final FacingTransformer FACING = new FacingTransformer();

    private static final Set<String> HORIZONTAL_FACINGS = Set.of("north", "south", "east", "west");

    private PasteBlockTransformers() {
    }

    public static BlockTransformer getTransformer(Block block) {
        if (block.getProperty("axis") != null) {
            return AXIS;
        }
        if (block.compare(Block.CRAFTER)) {
            return CRAFTER;
        }
        if (block.compare(Block.HOPPER)) {
            return HOPPER;
        }
        String facing = block.getProperty("facing");
        if (facing != null && HORIZONTAL_FACINGS.contains(facing)) {
            return FACING;
        }
        return null;
    }
}
