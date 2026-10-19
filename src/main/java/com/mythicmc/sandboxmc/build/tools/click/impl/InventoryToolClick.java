package com.mythicmc.sandboxmc.build.tools.click.impl;

import com.mythicmc.sandboxmc.build.tools.click.ToolClick;
import com.mythicmc.sandboxmc.build.tools.click.ToolClickSide;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.item.ItemStack;

public final class InventoryToolClick extends ToolClick {
    private final InventoryPreClickEvent event;

    public InventoryToolClick(ToolClickSide side, ItemStack item, InventoryPreClickEvent event) {
        super(side, item);
        this.event = event;
    }

    public InventoryPreClickEvent event() {
        return event;
    }
}
