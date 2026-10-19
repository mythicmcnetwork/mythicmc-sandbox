package com.mythicmc.sandboxmc.core.gui;

import com.mythicmc.sandboxmc.core.text.CoreStrings;

import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * The style-guide confirmation menu: 3 rows, two wool items spaced apart in the centre so
 * nobody misclicks, with the exact thing being confirmed on a tile between them. Lime confirms
 * (closes and runs the action), red cancels (returns to the previous screen via {@code onCancel}).
 */
public final class ConfirmMenu extends Menu {

    private final Material icon;
    private final String name;
    private final List<String> detail;
    private final Runnable onConfirm;
    private final Runnable onCancel;

    /**
     * Icon form: the centre tile shows the exact item being confirmed (an auction listing, a
     * home block, a shop item), so the player sees what they are acting on. {@code name} should
     * already carry its colour.
     */
    public ConfirmMenu(Player viewer, String title, Material icon, String name,
                       List<String> detail, Runnable onConfirm, Runnable onCancel) {
        super(viewer, title, 3);
        this.icon = icon;
        this.name = name;
        this.detail = detail;
        this.onConfirm = onConfirm;
        this.onCancel = onCancel;
    }

    /** Convenience form with no specific item: the centre tile is a paper note. */
    public ConfirmMenu(Player viewer, String title, String name, List<String> detail,
                       Runnable onConfirm, Runnable onCancel) {
        this(viewer, title, Material.PAPER, name, detail, onConfirm, onCancel);
    }

    @Override
    protected void build() {
        // Lime (Confirm) at 11, the question tile at 13, Red (Cancel) at 15: centre row, well
        // spaced so a fat click can't hit the wrong one. The wool labels are actions, so they
        // stay plain (never small caps).
        set(11, Items.of(Material.LIME_WOOL).name(CoreStrings.text(viewer, "gui.confirm")).clean().build(), t -> {
            viewer.closeInventory();
            if (onConfirm != null) {
                onConfirm.run();
            }
        });
        set(13, Items.of(icon).name(name).lore(detail).clean().build());
        set(15, Items.of(Material.RED_WOOL).name(CoreStrings.text(viewer, "gui.cancel")).clean().build(), t -> {
            if (onCancel != null) {
                onCancel.run();
            } else {
                viewer.closeInventory();
            }
        });
    }
}
