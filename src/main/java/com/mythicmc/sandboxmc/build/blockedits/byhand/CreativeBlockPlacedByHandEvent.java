package com.mythicmc.sandboxmc.build.blockedits.byhand;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.player.PlayerBlockPlaceEvent;
import net.minestom.server.event.trait.BlockEvent;
import net.minestom.server.event.trait.PlayerInstanceEvent;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockFace;
import org.jetbrains.annotations.NotNull;

public record CreativeBlockPlacedByHandEvent(Player player, Block block, BlockFace blockFace,
                                             BlockVec blockPosition, PlayerHand hand)
        implements PlayerInstanceEvent, BlockEvent {

    public CreativeBlockPlacedByHandEvent(PlayerBlockPlaceEvent event) {
        this(event.getPlayer(), event.getBlock(), event.getBlockFace(), event.getBlockPosition(), event.getHand());
    }

    public CreativeBlockPlacedByHandEvent(BuildPlayer player, Block block, BlockFace face, BlockVec blockPos,
                                          PlayerHand hand) {
        this(player.getPlayer(), block, face, blockPos, hand);
    }

    public BuildPlayer getCreativePlayer() {
        return BuildPlayer.of(player);
    }

    @Override
    public @NotNull Player getPlayer() {
        return player;
    }

    @Override
    public @NotNull Block getBlock() {
        return block;
    }

    @Override
    public @NotNull BlockVec getBlockPosition() {
        return blockPosition;
    }
}
