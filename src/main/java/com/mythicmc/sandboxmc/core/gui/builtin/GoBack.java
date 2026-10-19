package com.mythicmc.sandboxmc.core.gui.builtin;

import com.mythicmc.sandboxmc.core.gui.BuiltMenu;
import com.mythicmc.sandboxmc.core.gui.Items;
import com.mythicmc.sandboxmc.core.gui.Menu;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

/**
 * The back button for the {@link BuiltMenu} path, where a menu knows the title it returns to and the
 * action that takes it there rather than holding a live parent menu. {@link GoBackButton} is the same
 * tile for the {@code ChestButton} path; the two render identically.
 */
public final class GoBack {
    private GoBack() {
    }

    /** The tile itself, named for the menu it returns to. */
    public static ItemStack tile(String parentTitle) {
        return Items.of(Material.ARROW)
                .name("<title>🔙 <gray>" + parentTitle)
                .clean().build();
    }

    /** Where it sits: directly left of Close on the bottom row of a menu this tall. */
    public static int slot(int rows) {
        return (rows - 1) * 9 + 3;
    }

    /** The click sound the tile plays, for a menu that has to place the tile itself. */
    public static void click(Player player) {
        player.playSound(Menu.CLICK_SOUND);
    }

    /** Place it on an imperative menu of the given height. */
    public static void place(BuiltMenu menu, Player player, int rows, String parentTitle, Runnable back) {
        menu.put(slot(rows), tile(parentTitle), click -> back.run());
    }
}
