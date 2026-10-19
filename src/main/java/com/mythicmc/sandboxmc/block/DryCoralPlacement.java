package com.mythicmc.sandboxmc.block;

import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockManager;
import net.minestom.server.instance.block.rule.BlockPlacementRule;

/** Places corals dry; the library auto-waterlogs them in water, a builder wants to add water themselves. */
public final class DryCoralPlacement {

    private DryCoralPlacement() {
    }

    public static void register() {
        BlockManager blocks = MinecraftServer.getBlockManager();
        for (Block block : Block.values()) {
            String name = block.key().value();
            if (!name.contains("coral") || name.contains("coral_block")) {
                continue;
            }
            if (block.getProperty("waterlogged") == null) {
                continue;
            }
            BlockPlacementRule original = blocks.getBlockPlacementRule(block);
            // No library rule: Minestom already places the default (dry) state.
            if (original == null) {
                continue;
            }
            blocks.registerBlockPlacementRule(new DryRule(original));
        }
    }

    private static final class DryRule extends BlockPlacementRule {
        private final BlockPlacementRule delegate;

        private DryRule(BlockPlacementRule delegate) {
            super(delegate.getBlock());
            this.delegate = delegate;
        }

        @Override
        public Block blockPlace(PlacementState placementState) {
            Block placed = delegate.blockPlace(placementState);
            if (placed != null && placed.getProperty("waterlogged") != null) {
                placed = placed.withProperty("waterlogged", "false");
            }
            return placed;
        }

        @Override
        public Block blockUpdate(UpdateState updateState) {
            return delegate.blockUpdate(updateState);
        }

        @Override
        public boolean isSelfReplaceable(Replacement replacement) {
            return delegate.isSelfReplaceable(replacement);
        }

        @Override
        public int maxUpdateDistance() {
            return delegate.maxUpdateDistance();
        }
    }
}
