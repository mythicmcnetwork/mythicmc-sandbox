package com.mythicmc.sandboxmc.build.blocks.transforms.impl;

import com.mythicmc.sandboxmc.build.blocks.handlers.CrafterBlock;
import com.mythicmc.sandboxmc.build.blocks.properties.enums.FrontAndTop;
import com.mythicmc.sandboxmc.build.blocks.transforms.BlockTransformer;
import com.mythicmc.sandboxmc.build.blocks.transforms.FlipTransform;
import com.mythicmc.sandboxmc.build.blocks.transforms.RotationTransform;
import net.minestom.server.instance.block.Block;

public class CrafterTransformer implements BlockTransformer {
    @Override
    public Block rotate(Block block, RotationTransform rotation) {
        FrontAndTop orientation = CrafterBlock.ORIENTATION.get(block);

        FrontAndTop rotated = FrontAndTop.from(
                rotation.rotate(orientation.front()),
                rotation.rotate(orientation.top())
        );

        return CrafterBlock.ORIENTATION.get(rotated).on(block);
    }

    @Override
    public Block flip(Block block, FlipTransform flip) {
        return block; // TODO
    }
}
