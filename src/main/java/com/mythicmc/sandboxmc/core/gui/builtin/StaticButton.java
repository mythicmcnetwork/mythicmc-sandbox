package com.mythicmc.sandboxmc.core.gui.builtin;

import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;

public class StaticButton implements ChestButton {
    private final ItemStack item;

    public StaticButton(ItemStack item) {
        this.item = item;
    }

    public StaticButton(ItemBuilder2 builder) {
        this(builder.build());
    }

    @Override
    public ItemStack renderButton(Player player) {
        return item;
    }
}
