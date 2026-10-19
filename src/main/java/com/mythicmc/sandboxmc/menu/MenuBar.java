package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

/**
 * The bottom bar: back left of centre, close in the centre, the menu's own action right of centre.
 * Button types stay the caller's, since they carry each area's own sound and gate.
 */
final class MenuBar {

    private MenuBar() {
    }

    static ItemStack close() {
        return MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text("menu.menu-bar.close.name")), new Lore());
    }

    /**
     * The back stack, naming where it returns to (e.g. "Sandbox Manager"), not "Back". Goes at {@code bottomCenter() -
     * 1}.
     */
    static ItemStack back(String destination) {
        return new ItemBuilder2(Material.ARROW)
                .name(MiniText.mm("<title>🔙 <gray>" + destination))
                .build();
    }
}
