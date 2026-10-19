package com.mythicmc.sandboxmc.block;

import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;

/**
 * How the block hooks write a player's edit. Build sets the block directly; the Sandbox installs a
 * writer that sends shared-world edits through the world's diff store (BlockModule).
 */
public final class BlockEdits {

    /** Returns false when the edit was refused, for example on a protected structure. */
    public interface Writer {
        boolean set(Player player, Instance instance, BlockVec pos, Block block);
    }

    private static volatile Writer writer = (player, instance, pos, block) -> {
        instance.setBlock(pos, block);
        return true;
    };

    private BlockEdits() {
    }

    public static void install(Writer installed) {
        writer = installed;
    }

    static boolean set(Player player, Instance instance, BlockVec pos, Block block) {
        return writer.set(player, instance, pos, block);
    }
}
