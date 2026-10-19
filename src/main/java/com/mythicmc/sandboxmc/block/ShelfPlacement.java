package com.mythicmc.sandboxmc.block;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockManager;
import net.minestom.server.instance.block.rule.BlockPlacementRule;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.utils.Direction;

import java.util.Locale;

/**
 * Connects wooden shelves: the library's generic FacingPlacementRule never sets side_chain, so adjacent shelves render
 * as unconnected.
 */
public final class ShelfPlacement {

    private ShelfPlacement() {
    }

    public static void register() {
        BlockManager blocks = MinecraftServer.getBlockManager();
        for (Block block : Block.values()) {
            if (block.getProperty("side_chain") == null) {
                continue;
            }
            BlockPlacementRule original = blocks.getBlockPlacementRule(block);
            if (original == null) {
                continue;
            }
            blocks.registerBlockPlacementRule(new ShelfRule(original));
        }
    }

    private static Direction rotateRight(Direction dir) {
        return switch (dir) {
            case NORTH -> Direction.EAST;
            case EAST -> Direction.SOUTH;
            case SOUTH -> Direction.WEST;
            case WEST -> Direction.NORTH;
            default -> dir;
        };
    }

    /**
     * Resolves side_chain from same-block, same-facing neighbours; left is facing.rotateL, right is facing.rotateR, as
     * for doors. Never null, so the shelf is never removed.
     */
    private static Block withChain(Block block, Block.Getter instance, Point pos) {
        String facing = block.getProperty("facing");
        if (facing == null) {
            return block;
        }
        Direction front = Direction.valueOf(facing.toUpperCase());
        Direction right = rotateRight(front);
        Direction left = right.opposite();
        boolean onLeft = connects(block, instance, pos, left);
        boolean onRight = connects(block, instance, pos, right);
        String chain = onLeft && onRight ? "center" : onLeft ? "left" : onRight ? "right" : "unconnected";
        return block.withProperty("side_chain", chain);
    }

    private static boolean connects(Block block, Block.Getter instance, Point pos, Direction dir) {
        Block neighbor = instance.getBlock(pos.blockX() + dir.normalX(), pos.blockY(), pos.blockZ() + dir.normalZ());
        return neighbor.key().equals(block.key())
                && block.getProperty("facing").equals(neighbor.getProperty("facing"));
    }

    private static final class ShelfRule extends BlockPlacementRule {
        private final BlockPlacementRule delegate;

        private ShelfRule(BlockPlacementRule delegate) {
            super(delegate.getBlock());
            this.delegate = delegate;
        }

        /**
         * Facing is computed here: yaw only (the generic rule throws on up/down), flipped so the shelf faces the
         * placer.
         */
        @Override
        public Block blockPlace(PlacementState state) {
            Pos player = state.playerPosition();
            if (player == null) {
                return withChain(state.block(), state.instance(), state.placePosition());
            }
            Direction front = HorizontalFacingPlacement.horizontalLook(player.yaw()).opposite();
            Block placed = state.block()
                    .withProperty("facing", front.name().toLowerCase(Locale.ROOT));
            return withChain(placed, state.instance(), state.placePosition());
        }

        @Override
        public Block blockUpdate(UpdateState state) {
            return withChain(state.currentBlock(), state.instance(), state.blockPosition());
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
