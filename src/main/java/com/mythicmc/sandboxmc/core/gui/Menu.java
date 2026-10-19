package com.mythicmc.sandboxmc.core.gui;

import com.mythicmc.sandboxmc.core.text.Text;
import com.mythicmc.sandboxmc.core.text.CoreStrings;
import net.kyori.adventure.sound.Sound;
import net.minestom.server.entity.Player;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.sound.SoundEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Base for click-routed display menus, the Minestom port of anubis-gui's Menu. Builds a
 * chest {@link Inventory}, registers a click handler per slot, and the shared {@link Menus}
 * router cancels the raw click and dispatches it back here. Carries the style-guide anchors:
 * Close bottom-middle labelled exactly {@code <red>Close}, Back directly left of it, page arrows
 * in the bottom corners, and never the outer border of a 6-row menu.
 *
 * <p>Minestom inventories have no holder, so routing tracks player -> menu in
 * {@link Menus} instead of tagging the inventory. Call {@link Menus#register()} once at
 * startup or clicks do nothing.</p>
 */
public abstract class Menu {

    // The menu sounds: every button clicks, and the page arrows in the
    // bottom corners turn a page instead. Played once here on dispatch, so no handler plays its own.
    public static final Sound CLICK_SOUND =
            Sound.sound(SoundEvent.UI_BUTTON_CLICK, Sound.Source.MASTER, 0.6F, 1.0F);
    public static final Sound PAGE_SOUND =
            Sound.sound(SoundEvent.ITEM_BOOK_PAGE_TURN, Sound.Source.MASTER, 0.8F, 1.2F);

    protected final Player viewer;
    private final String title;
    private final int rows;
    private final Map<Integer, Consumer<ClickType>> handlers = new HashMap<>();
    private Inventory inventory;

    protected Menu(Player viewer, String title, int rows) {
        this.viewer = viewer;
        this.title = title;
        this.rows = Math.max(1, Math.min(rows, 6));
    }

    /** Populate items and click handlers. Called on open and refresh. */
    protected abstract void build();

    /**
     * The window title to render, resolved on every {@link #open()}. Overridden by paginated
     * menus to fold the current page into the title (the style guide wants "... (Page 2)").
     */
    protected String renderTitle() {
        return title;
    }

    private InventoryType type() {
        return switch (rows) {
            case 1 -> InventoryType.CHEST_1_ROW;
            case 2 -> InventoryType.CHEST_2_ROW;
            case 3 -> InventoryType.CHEST_3_ROW;
            case 4 -> InventoryType.CHEST_4_ROW;
            case 5 -> InventoryType.CHEST_5_ROW;
            default -> InventoryType.CHEST_6_ROW;
        };
    }

    public final void open() {
        this.inventory = new Inventory(type(), MenuTitles.decorate(type(), Text.parse(renderTitle())));
        handlers.clear();
        build();
        Menus.track(viewer, this);
        viewer.openInventory(inventory);
    }

    /**
     * Whether this exact menu is still the viewer's open top inventory. Menus that mutate
     * themselves across ticks (an animated reel, a live countdown) check this before touching
     * their inventory, so they bail cleanly when the player closes the window or logs off.
     */
    public final boolean isViewing() {
        return inventory != null && viewer.getOpenInventory() == inventory;
    }

    /** Rebuild in place (after a state change) without reopening the window. */
    public final void refresh() {
        if (inventory == null) {
            open();
            return;
        }
        inventory.clear();
        handlers.clear();
        build();
    }

    protected final void set(int slot, ItemStack item, Consumer<ClickType> onClick) {
        if (slot < 0 || slot >= rows * 9) {
            return;
        }
        inventory.setItemStack(slot, item);
        if (onClick != null) {
            handlers.put(slot, onClick);
        }
    }

    protected final void set(int slot, ItemStack item) {
        set(slot, item, null);
    }

    private int lastRowStart() {
        return (rows - 1) * 9;
    }

    /** Bottom-left corner (previous page). */
    protected final int slotPrev() {
        return lastRowStart();
    }

    /** Bottom-right corner (next page). */
    protected final int slotNext() {
        return lastRowStart() + 8;
    }

    /** Bottom-middle (close). */
    protected final int slotClose() {
        return lastRowStart() + 4;
    }

    /** Directly left of close (back). */
    protected final int slotBack() {
        return lastRowStart() + 3;
    }

    /**
     * Standard close button (bottom-middle), labelled exactly {@code <red>Close} per the guide, on a
     * {@code BARRIER} and never an arrow: an arrow means "go somewhere" and Close goes nowhere. No
     * lore, the name says all of it. Clicks like every other button.
     */
    protected final void placeClose() {
        set(slotClose(), Items.of(Material.BARRIER)
                        .name(CoreStrings.text(viewer, "gui.close"))
                        .clean().build(),
                t -> viewer.closeInventory());
    }

    /**
     * Back button (directly left of Close). One line, and it names the place it returns to rather
     * than the act of returning: the back glyph in the title pink, then the destination in grey,
     * which is the tile {@code GoBackButton} and {@code GoBack.tile()} render on the other two menu
     * paths. Out of small caps (a nav action, not a title). Plays the click sound.
     */
    protected final void placeBack(String destinationName, Runnable back) {
        set(slotBack(), Items.of(Material.ARROW)
                        .name(CoreStrings.text(viewer, "gui.back", "destination", destinationName))
                        .clean().build(),
                t -> back.run());
    }

    void dispatch(int slot, ClickType type) {
        Consumer<ClickType> handler = handlers.get(slot);
        if (handler != null) {
            viewer.playSound(slot == slotPrev() || slot == slotNext() ? PAGE_SOUND : CLICK_SOUND);
            handler.accept(type);
        }
    }

    /** The open inventory instance, read by {@link Menus} to match a click to this menu. */
    Inventory inventory() {
        return inventory;
    }

    public Player viewer() {
        return viewer;
    }

    protected final int rows() {
        return rows;
    }
}
