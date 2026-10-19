package com.mythicmc.sandboxmc.block;

import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.rule.BlockPlacementRule;

/**
 * Clicking fire (or any replaceable block with no rule) places into that cell, as vanilla does, instead of one block
 * past it: Minestom only replaces the clicked block when its rule says so. Ported from Duels. Fills only blocks with no
 * rule, so it must run after every other placement registration.
 */
public final class ReplaceablePlacement {

    private ReplaceablePlacement() {
    }

    public static void register() {
        var blocks = MinecraftServer.getBlockManager();
        for (Block block : Block.values()) {
            if (block.replaceable() && !block.liquid() && !block.air() && blocks.getBlockPlacementRule(block) == null) {
                blocks.registerBlockPlacementRule(new Rule(block));
            }
        }
    }

    private static final class Rule extends BlockPlacementRule {

        private Rule(Block block) {
            super(block);
        }

        @Override
        public Block blockPlace(PlacementState state) {
            return state.block();
        }

        // Vanilla canBeReplaced: a snow layer only while it is a single layer.
        @Override
        public boolean isSelfReplaceable(Replacement replacement) {
            Block clicked = replacement.block();
            return !clicked.compare(Block.SNOW) || "1".equals(clicked.getProperty("layers"));
        }

        @Override
        public int maxUpdateDistance() {
            return 0;
        }
    }
}
