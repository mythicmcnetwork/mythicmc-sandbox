package com.mythicmc.sandboxmc.block;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockFace;
import net.minestom.server.instance.block.rule.BlockPlacementRule;
import net.minestom.server.item.Material;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ReplaceablePlacementTest {
    private static final BlockPlacementRule EXISTING = new BlockPlacementRule(Block.SHORT_GRASS) {
        @Override public Block blockPlace(PlacementState state) { return state.block(); }
    };

    @BeforeAll static void register() {
        try { MinecraftServer.init(); } catch (IllegalStateException alreadyInitialized) { }
        MinecraftServer.getBlockManager().registerBlockPlacementRule(EXISTING);
        ReplaceablePlacement.register();
    }

    private static boolean replaces(Block clicked) {
        var rule = MinecraftServer.getBlockManager().getBlockPlacementRule(clicked);
        return rule != null && rule.isSelfReplaceable(
                new BlockPlacementRule.Replacement(clicked, BlockFace.TOP, Vec.ZERO, false, Material.STONE));
    }

    @Test void fireIsReplacedInPlace() {
        assertTrue(replaces(Block.FIRE));
        assertTrue(replaces(Block.SOUL_FIRE));
    }

    @Test void onlyASingleSnowLayerIsReplaceable() {
        assertTrue(replaces(Block.SNOW.withProperty("layers", "1")));
        assertFalse(replaces(Block.SNOW.withProperty("layers", "2")));
    }

    @Test void existingRulesAirAndLiquidsAreLeftAlone() {
        assertSame(EXISTING, MinecraftServer.getBlockManager().getBlockPlacementRule(Block.SHORT_GRASS));
        assertNull(MinecraftServer.getBlockManager().getBlockPlacementRule(Block.AIR));
        assertNull(MinecraftServer.getBlockManager().getBlockPlacementRule(Block.WATER));
    }
}
