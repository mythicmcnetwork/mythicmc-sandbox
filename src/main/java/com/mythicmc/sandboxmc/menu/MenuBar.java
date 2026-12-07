package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

/**
 * Shared tile pieces. The bottom bar: back left of centre, close in the centre, the menu's own action right of centre.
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

    /** An arrow whose name is a whole MiniMessage label, e.g. {@code <title>🔙 <gray>Sandbox Manager}. */
    static ItemStack arrow(String nameMM) {
        return tile(Material.ARROW, nameMM, new Lore());
    }

    static ItemStack tile(Material material, String nameMM, Lore lore) {
        return MenuStack.of(material, MiniText.mm(nameMM), lore);
    }

    /** A tile that glows while {@code glow}, the usual mark of a setting that is on or chosen. */
    static ItemStack tile(Material material, String nameMM, Lore lore, boolean glow) {
        ItemBuilder2 builder = MenuStack.of(material).hideFlags().name(MiniText.mm(nameMM)).lore(lore);
        return (glow ? builder.glowing() : builder).build();
    }

    /** One lore line per string; an empty string is a blank line. */
    static Lore lines(String... lines) {
        return append(new Lore(), lines);
    }

    /** {@code description} word-wrapped, then {@link #lines}. */
    static Lore wrapped(String description, String... lines) {
        return append(new Lore().wrap(description), lines);
    }

    /** The multi-line string {@code key}, then {@link #lines}. */
    static Lore block(String key, String... lines) {
        return append(lines(Strings.lines(key).toArray(String[]::new)), lines);
    }

    private static Lore append(Lore lore, String... lines) {
        for (String line : lines) {
            if (line.isEmpty()) {
                lore.addEmpty();
            } else {
                lore.add(line);
            }
        }
        return lore;
    }
}
