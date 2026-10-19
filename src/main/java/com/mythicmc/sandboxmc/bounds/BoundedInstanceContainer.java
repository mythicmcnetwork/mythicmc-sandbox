package com.mythicmc.sandboxmc.bounds;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.ChunkLoader;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockFace;
import net.minestom.server.instance.block.BlockHandler;
import net.minestom.server.instance.block.rule.BlockPlacementRule;
import net.minestom.server.registry.RegistryKey;
import net.minestom.server.world.DimensionType;

import java.util.UUID;

/**
 * An {@link InstanceContainer} that refuses any block write outside its registered {@link WorldBounds}. {@link WorldBoundsService}'s listeners only catch player-driven actions; programmatic writes like fluid spread (blocks-and-stuff calls {@code instance.setBlock}, with no cancellable event for fluid entering air) would otherwise flow past the plot edge into the void.
 * Out-of-bounds AIR writes are dropped too, harmlessly. With enforcement off or the instance unbounded, {@link WorldBoundsService#allows} returns true and this adds nothing.
 * It is also the choke point for the {@code BLOCK_UPDATES} gamerule: with {@link #setBlockUpdatesEnabled} false, every write forces {@code doBlockUpdates=false} so neighbours are not notified. Fluids self-schedule and are frozen separately in {@code GameRuleService}.
 * Minestom gates a block's OWN placement rule (rotation, facing, waterlog, a custom head's profile NBT and skull handler) on the same {@code doBlockUpdates} flag, so forcing it false in {@link #placeBlock} would strip them (a floor head came out a blank Steve facing north). The override applies the placement rule by hand, then writes with updates off.
 */
public class BoundedInstanceContainer extends InstanceContainer {

    // The BLOCK_UPDATES gamerule mirrored onto the instance (true = normal), set by GameRuleService.applyWorld.
    private volatile boolean blockUpdatesEnabled = true;
    private volatile java.util.function.BooleanSupplier writeAuthority = () -> true;

    /** Asked on the instance tick, so the supplier must be cheap and never block on I/O. */
    public void setWriteAuthority(java.util.function.BooleanSupplier authority) {
        this.writeAuthority = java.util.Objects.requireNonNull(authority);
    }
    public boolean isWritable() { return writeAuthority.getAsBoolean(); }

    @Override public void tick(long time) { if (isWritable()) super.tick(time); }

    @Override public void setBiome(int x, int y, int z, RegistryKey<net.minestom.server.world.biome.Biome> biome) {
        if (isWritable()) super.setBiome(x, y, z, biome);
    }

    public BoundedInstanceContainer(RegistryKey<DimensionType> dimensionType, ChunkLoader loader) {
        super(UUID.randomUUID(), dimensionType, loader);
    }

    public void setBlockUpdatesEnabled(boolean enabled) {
        this.blockUpdatesEnabled = enabled;
    }

    public boolean isBlockUpdatesEnabled() {
        return blockUpdatesEnabled;
    }

    @Override
    public void setBlock(int x, int y, int z, Block block, boolean doBlockUpdates) {
        if (!isWritable() || !WorldBoundsService.allowsBlock(this, x, y, z)) {
            return;
        }
        super.setBlock(x, y, z, block, doBlockUpdates && blockUpdatesEnabled);
    }

    /**
     * Reading an unloaded chunk answers AIR instead of throwing. Chunk loading reads across chunk boundaries: Polar restores a block entity via {@code Chunk#setBlock}, running placement rules like blocks-and-stuff's {@code ConcretePowderRule}, which reads a neighbour in a chunk that legitimately isn't loaded yet.
     * The default NPE fails the whole chunk load and the client sits on "Loading terrain..." forever, making a plot with concrete powder beside water unjoinable. The cost of AIR is that such a powder block converts on its next update instead of on load.
     */
    @Override
    public Block getBlock(int x, int y, int z, Condition condition) {
        if (getChunkAt(x, z) == null) {
            return Block.AIR;
        }
        return super.getBlock(x, y, z, condition);
    }

    @Override
    public boolean placeBlock(BlockHandler.Placement placement, boolean doBlockUpdates) {
        if (!isWritable()) return false;
        if (blockUpdatesEnabled) {
            return super.placeBlock(placement, doBlockUpdates);
        }
        // Block updates are frozen, but doBlockUpdates=false would also skip the block's own placement rule (a placed head loses rotation and skin). Run the rule ourselves, then write via setBlock with updates off, which also applies the bounds check. Null means the rule rejected it.
        Block resolved = applyPlacementRule(placement);
        if (resolved == null) {
            return false;
        }
        Point pos = placement.getBlockPosition();
        setBlock(pos.blockX(), pos.blockY(), pos.blockZ(), resolved, false);
        return true;
    }

    /**
     * Runs a block's own placement rule (rotation, facing, waterlog, head profile and skull handler), mirroring InstanceContainer without the neighbour cascade. Null if the rule rejected it; a block with no rule places as-is.
     */
    private Block applyPlacementRule(BlockHandler.Placement placement) {
        Block block = placement.getBlock();
        BlockPlacementRule rule = MinecraftServer.getBlockManager().getBlockPlacementRule(block);
        if (rule == null) {
            return block;
        }
        Point pos = placement.getBlockPosition();
        BlockPlacementRule.PlacementState state;
        if (placement instanceof BlockHandler.PlayerPlacement player) {
            Player p = player.getPlayer();
            state = new BlockPlacementRule.PlacementState(this, block, player.getBlockFace(), pos,
                    new Vec(player.getCursorX(), player.getCursorY(), player.getCursorZ()),
                    p.getPosition(), p.getItemInHand(player.getHand()), p.isSneaking());
        } else {
            state = new BlockPlacementRule.PlacementState(this, block, null, pos,
                    null, null, null, false);
        }
        return rule.blockPlace(state);
    }

    @Override
    public boolean breakBlock(Player player, Point blockPosition, BlockFace blockFace, boolean doBlockUpdates) {
        return isWritable() && super.breakBlock(player, blockPosition, blockFace, doBlockUpdates && blockUpdatesEnabled);
    }
}
