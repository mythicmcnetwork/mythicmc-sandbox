package com.mythicmc.sandboxmc.build.blocks.transforms.impl;

import com.mythicmc.sandboxmc.build.blocks.handlers.FacingXZBlock;
import com.mythicmc.sandboxmc.build.blocks.properties.enums.FacingXZ;
import com.mythicmc.sandboxmc.build.blocks.transforms.BlockTransformer;
import com.mythicmc.sandboxmc.build.blocks.transforms.FlipTransform;
import com.mythicmc.sandboxmc.build.blocks.transforms.RotationTransform;
import net.minestom.server.instance.block.Block;

public class FacingTransformer implements BlockTransformer {
    @Override
    public Block rotate(Block block, RotationTransform rotation) {
        FacingXZ facing = FacingXZBlock.FACING_XZ.get(block);
        facing = facing.rotate(rotation);
        return FacingXZBlock.FACING_XZ.get(facing).on(block);
    }

    @Override
    public Block flip(Block block, FlipTransform flip) {
        FacingXZ facing = FacingXZBlock.FACING_XZ.get(block);
        facing = facing.flip(flip);
        return FacingXZBlock.FACING_XZ.get(facing).on(block);
    }
}
