package com.mythicmc.sandboxmc.build.tools;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import net.minestom.server.item.ItemStack;

public interface TickingTool {
    default void tickHolding(BuildPlayer player, ItemStack inHand) {
    }

    default void tickWithoutHolding(BuildPlayer player) {
    }
}
