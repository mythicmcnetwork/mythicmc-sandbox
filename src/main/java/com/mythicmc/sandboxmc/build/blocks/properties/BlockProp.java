package com.mythicmc.sandboxmc.build.blocks.properties;

import com.mythicmc.sandboxmc.build.blocks.properties.enums.FacingXZ;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.rule.BlockPlacementRule;

public record BlockProp(
        String key,
        String value
) {
    public Block on(Block block) {
        return block.withProperty(key(), value());
    }

    public Block on(BlockPlacementRule.PlacementState state) {
        return on(state.block());
    }

    public static final EnumProp<FacingXZ> FACING_XZ = new EnumProp<>("facing", FacingXZ.class);
}
