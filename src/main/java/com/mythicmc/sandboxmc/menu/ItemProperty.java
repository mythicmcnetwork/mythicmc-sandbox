package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.item.ItemDraft;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

public interface ItemProperty {

    String label();

    Material icon();

    String color();

    default boolean appliesTo(Material material) {
        return true;
    }

    boolean isSet(ItemDraft draft);

    String valueText(ItemDraft draft);

    default boolean optional() {
        return true;
    }

    void edit(Player player, ItemDraft draft, Runnable reopen);

    default void clear(Player player, ItemDraft draft, Runnable reopen) {
    }
}
