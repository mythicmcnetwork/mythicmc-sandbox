package com.mythicmc.sandboxmc.core.gui.util;

import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import net.minestom.server.entity.Player;

public final class IsMenuOpen {
    private IsMenuOpen() {
    }

    public static boolean check(Player player, Class<?> menuClass) {
        return ChestMenuInv.hasOpen(player, menuClass);
    }
}
