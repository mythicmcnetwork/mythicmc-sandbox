package com.mythicmc.sandboxmc.core.gui.autoupdate;

import net.minestom.server.entity.Player;

public interface AutoUpdateButton {
    boolean shouldRerender(Player player);

    static void setup() {

    }
}
