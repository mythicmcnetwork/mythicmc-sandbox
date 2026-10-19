package com.mythicmc.sandboxmc.block;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockManager;
import net.minestom.server.instance.block.rule.BlockPlacementRule;
import org.everbuild.blocksandstuff.blocks.placement.GroundedPlantBlockPlacementRule;

import java.util.Set;

/** Lets flowers and saplings plant on grass: the library's dirt tag in this Minestom build omits grass_block. */
public final class PlantPlacement {

    // Matched by block name so farmland moisture states count.
    private static final Set<String> SUPPORTS = Set.of(
            "grass_block", "dirt", "coarse_dirt", "rooted_dirt", "podzol", "mycelium",
            "moss_block", "mud", "muddy_mangrove_roots", "farmland");

    private PlantPlacement() {
    }

    public static void register() {
        BlockManager blocks = MinecraftServer.getBlockManager();
        for (Block block : Block.values()) {
            if (blocks.getBlockPlacementRule(block) instanceof GroundedPlantBlockPlacementRule) {
                blocks.registerBlockPlacementRule(new PlantRule(block));
            }
        }
    }

    private static boolean supported(Block.Getter instance, Point pos) {
        Block below = instance.getBlock(pos.blockX(), pos.blockY() - 1, pos.blockZ());
        return SUPPORTS.contains(below.key().value());
    }

    private static final class PlantRule extends BlockPlacementRule {
        private PlantRule(Block block) {
            super(block);
        }

        @Override
        public Block blockPlace(PlacementState state) {
            return supported(state.instance(), state.placePosition()) ? state.block() : null;
        }

        @Override
        public Block blockUpdate(UpdateState state) {
            return supported(state.instance(), state.blockPosition()) ? state.currentBlock() : Block.AIR;
        }
    }
}
