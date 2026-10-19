package com.mythicmc.sandboxmc.core.gui;

import net.minestom.server.event.inventory.InventoryPreClickEvent;

public final class ChestMenuListeners {
    public void onInventoryClick(InventoryPreClickEvent event) {
        // claim: another router may already have handed this same click over. See ChestMenu#claim.
        if (event.getInventory() instanceof ChestMenuInv inv) {
            if (inv.getMenu().claim(event)) {
                inv.getMenu().handleClickMenuInventory(event);
            }
        } else if (event.getPlayer().getOpenInventory() instanceof ChestMenuInv open) {
            if (open.getMenu().claim(event)) {
                open.getMenu().handleClickPlayerInventoryWhileOpen(event);
            }
        }
    }
}
