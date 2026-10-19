package com.mythicmc.sandboxmc.build.blocks.transforms.impl;

import com.mythicmc.sandboxmc.build.blocks.handlers.FacingXZBlock;
import com.mythicmc.sandboxmc.build.blocks.handlers.HopperBlock;
import com.mythicmc.sandboxmc.build.blocks.properties.enums.FacingHopper;
import com.mythicmc.sandboxmc.build.blocks.properties.enums.FacingXZ;
import com.mythicmc.sandboxmc.build.blocks.transforms.BlockTransformer;
import com.mythicmc.sandboxmc.build.blocks.transforms.FlipTransform;
import com.mythicmc.sandboxmc.build.blocks.transforms.RotationTransform;
import net.minestom.server.instance.block.Block;

public class HopperTransformer implements BlockTransformer {
    @Override
    public Block rotate(Block block, RotationTransform rotation) {
        FacingHopper facing = HopperBlock.FACING.get(block);
        facing = facing.rotate(rotation);
        return HopperBlock.FACING.get(facing).on(block);
    }

    @Override
    public Block flip(Block block, FlipTransform flip) {
        FacingHopper facing = HopperBlock.FACING.get(block);
        if (facing == FacingHopper.DOWN) {
            return block;
        }

        FacingXZ ehh = facing.toFacing();
        ehh = ehh.flip(flip);

        return FacingXZBlock.FACING_XZ.get(ehh).on(block);
    }
}
