package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.item.ItemDraft;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/** One row of the item editor. A null {@code clear} marks a required property: right-click edits it instead. */
record ItemProperty(String label, String iconKey, String color, Predicate<Material> scope,
                    Predicate<ItemDraft> isSet, Function<ItemDraft, String> value, Editor edit,
                    @Nullable Consumer<ItemDraft> clear) {

    @FunctionalInterface
    interface Editor {
        void edit(Player player, ItemDraft draft, Runnable reopen);
    }

    Material icon() {
        return Material.fromKey(iconKey);
    }

    boolean optional() {
        return clear != null;
    }

    ItemProperty only(Predicate<Material> materials) {
        return new ItemProperty(label, iconKey, color, materials, isSet, value, edit, clear);
    }
}
