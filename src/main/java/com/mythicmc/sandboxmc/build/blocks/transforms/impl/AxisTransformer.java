package com.mythicmc.sandboxmc.build.blocks.transforms.impl;

import com.mythicmc.sandboxmc.build.blocks.handlers.PillarBlock;
import com.mythicmc.sandboxmc.build.blocks.transforms.BlockTransformer;
import com.mythicmc.sandboxmc.build.blocks.transforms.FlipTransform;
import com.mythicmc.sandboxmc.build.blocks.transforms.RotationTransform;
import com.mythicmc.sandboxmc.build.support.Axis;
import net.minestom.server.instance.block.Block;

public class AxisTransformer implements BlockTransformer {
    @Override
    public Block rotate(Block block, RotationTransform rotation) {
        Axis axis = PillarBlock.AXIS.get(block);
        Axis rotated = rotateAxis(axis, rotation);
        return PillarBlock.AXIS.get(rotated).on(block);
    }

    private Axis rotateAxis(Axis axis, RotationTransform rotation) {
        return switch (rotation) {
            case NONE, CLOCKWISE_180 -> axis;
            case CLOCKWISE_90, CLOCKWISE_270 -> {
                if (axis == Axis.X) {
                    yield Axis.Z;
                }
                if (axis == Axis.Z) {
                    yield Axis.X;
                }
                yield axis;
            }
        };
    }

    @Override
    public Block flip(Block block, FlipTransform flip) {
        return block;
    }
}
