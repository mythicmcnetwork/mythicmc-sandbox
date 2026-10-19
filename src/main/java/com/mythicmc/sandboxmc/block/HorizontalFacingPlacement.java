package com.mythicmc.sandboxmc.block;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockManager;
import net.minestom.server.instance.block.rule.BlockPlacementRule;
import net.minestom.server.utils.Direction;
import org.everbuild.blocksandstuff.blocks.placement.FacingPlacementRule;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Stops horizontal-only blocks throwing when placed with a steep look: the library's FacingPlacementRule can set facing
 * up/down.
 */
public final class HorizontalFacingPlacement {

    // Blocks this scan took over; a test pins the set.
    private static final List<Block> WRAPPED = new ArrayList<>();

    private HorizontalFacingPlacement() {
    }

    static List<Block> wrapped() {
        return List.copyOf(WRAPPED);
    }

    public static void register() {
        BlockManager blocks = MinecraftServer.getBlockManager();
        for (Block block : Block.values()) {
            // Only the generic FacingPlacementRule is unsafe; hand-written rules and wrapped rules are skipped.
            if (!(blocks.getBlockPlacementRule(block) instanceof FacingPlacementRule rule)) {
                continue;
            }
            if (block.getProperty("facing") == null || acceptsVertical(block)) {
                continue;
            }
            blocks.registerBlockPlacementRule(new HorizontalRule(rule));
            WRAPPED.add(block);
        }
    }

    private static boolean acceptsVertical(Block block) {
        try {
            block.withProperty("facing", "up");
            return true;
        } catch (IllegalArgumentException rejected) {
            return false;
        }
    }

    /** The horizontal direction a yaw faces. Minecraft yaw: 0 = south, 90 = west, 180 = north. */
    static Direction horizontalLook(float yaw) {
        int quadrant = Math.floorMod(Math.round(yaw / 90f), 4);
        return switch (quadrant) {
            case 0 -> Direction.SOUTH;
            case 1 -> Direction.WEST;
            case 2 -> Direction.NORTH;
            default -> Direction.EAST;
        };
    }

    private static final class HorizontalRule extends BlockPlacementRule {
        private final BlockPlacementRule delegate;

        private HorizontalRule(BlockPlacementRule delegate) {
            super(delegate.getBlock());
            this.delegate = delegate;
        }

        @Override
        public Block blockPlace(PlacementState state) {
            Pos player = state.playerPosition();
            if (player == null) {
                // No placer (generated or pasted block): keep the arrived state.
                return state.block();
            }
            // Opposite, so the statue looks back at the placer.
            Direction front = horizontalLook(player.yaw()).opposite();
            return state.block().withProperty("facing", front.name().toLowerCase(Locale.ROOT));
        }

        @Override
        public Block blockUpdate(UpdateState state) {
            return delegate.blockUpdate(state);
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
