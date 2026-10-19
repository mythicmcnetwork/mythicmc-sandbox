package com.mythicmc.sandboxmc.core.gui;

import net.minestom.server.entity.Player;
import net.minestom.server.inventory.click.Click;

public record ButtonClick(Player player, Click click) {
    public boolean isRightClick() {
        return click instanceof Click.Right || click instanceof Click.RightShift;
    }

    public boolean isSneakClick() {
        return click instanceof Click.LeftShift || click instanceof Click.RightShift;
    }
}
