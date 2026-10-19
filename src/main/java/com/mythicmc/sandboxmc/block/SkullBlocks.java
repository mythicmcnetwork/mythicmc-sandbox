package com.mythicmc.sandboxmc.block;

import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockHandler;
import net.minestom.server.instance.block.BlockManager;
import net.minestom.server.instance.block.rule.BlockPlacementRule;
import org.everbuild.blocksandstuff.blocks.behavior.SkullDisplayRule;

/**
 * Keeps a custom player head's texture when placed and after reload; the library rule rebuilds the block without the
 * SkullDisplayRule handler.
 */
public final class SkullBlocks {

    private SkullBlocks() {
    }

    public static void register() {
        BlockManager blocks = MinecraftServer.getBlockManager();

        // Anvil keys the block-entity off the handler's own id ("minecraft:skull"), not the block key.
        BlockHandler skull = new SkullDisplayRule(Block.PLAYER_HEAD);
        blocks.registerHandler(skull.getKey(), () -> new SkullDisplayRule(Block.PLAYER_HEAD));

        BlockPlacementRule original = blocks.getBlockPlacementRule(Block.PLAYER_HEAD);
        if (original != null) {
            blocks.registerBlockPlacementRule(new SkinnedHeadRule(original));
        }
    }

    private static final class SkinnedHeadRule extends BlockPlacementRule {
        private final BlockPlacementRule delegate;

        private SkinnedHeadRule(BlockPlacementRule delegate) {
            super(delegate.getBlock());
            this.delegate = delegate;
        }

        @Override
        public Block blockPlace(PlacementState placementState) {
            Block placed = delegate.blockPlace(placementState);
            // withHandler keeps rotation/facing and profile NBT; the handler is what sends that NBT to the client.
            return placed == null ? null : placed.withHandler(new SkullDisplayRule(placed));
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
