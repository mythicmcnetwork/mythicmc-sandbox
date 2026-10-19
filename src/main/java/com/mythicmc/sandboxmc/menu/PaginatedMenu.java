package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * Content fills rows 1..(rows-3), columns 1-7; page arrows sit in the bottom corners and Close is placed
 * automatically. Subclasses add Back and extras in {@link #onLayout(int)}.
 */
public abstract class PaginatedMenu<T> extends Menu {

    private final int[] content;
    private final List<T> items;
    private final int page;
    private final int pages;
    private boolean laidOut;

    protected PaginatedMenu(int rows, String title, List<T> items, int page) {
        super(rows, pagedTitle(title, page, pageCount(items.size(), perPage(rows))));
        this.content = contentSlots(rows);
        this.items = items;
        this.pages = pageCount(items.size(), content.length);
        this.page = Math.max(0, Math.min(page, pages - 1));
        // layout() is deferred to open(): it calls subclass hooks that would read fields the subclass constructor has
        // not assigned yet.
    }

    @Override
    public void open(Player player) {
        if (!laidOut) {
            laidOut = true;
            layout();
        }
        super.open(player);
    }

    protected abstract ItemStack render(T item, int globalIndex);

    protected abstract void onClick(Player player, T item, int globalIndex);

    protected void onRightClick(Player player, T item, int globalIndex) {
        onClick(player, item, globalIndex);
    }

    protected void onShiftLeftClick(Player player, T item, int globalIndex) {
        onClick(player, item, globalIndex);
    }

    protected void onShiftRightClick(Player player, T item, int globalIndex) {
        onRightClick(player, item, globalIndex);
    }

    protected abstract void openPage(Player player, int targetPage);

    /**
     * Runs after content, page arrows and Close are placed; {@code placedOnThisPage} is how many tiles this page drew.
     */
    protected void onLayout(int placedOnThisPage) {
    }

    protected final int perPage() {
        return content.length;
    }

    protected final int contentSlot(int indexOnPage) {
        return content[indexOnPage];
    }

    protected final int page() {
        return page;
    }

    protected final int pages() {
        return pages;
    }

    private void layout() {
        int start = page * content.length;
        int placed = 0;
        for (int i = 0; i < content.length && start + i < items.size(); i++) {
            int globalIndex = start + i;
            T item = items.get(globalIndex);
            setButton(content[i], render(item, globalIndex),
                    p -> onClick(p, item, globalIndex),
                    p -> onRightClick(p, item, globalIndex),
                    p -> onShiftLeftClick(p, item, globalIndex),
                    p -> onShiftRightClick(p, item, globalIndex));
            placed++;
        }

        if (page > 0) {
            setPrevPage(arrow(Strings.text("menu.paginated-menu.previous-page")), p -> openPage(p, page - 1));
        }
        if (page < pages - 1) {
            setNextPage(arrow(Strings.text("menu.paginated-menu.next-page")), p -> openPage(p, page + 1));
        }

        setClose(new ItemBuilder(Material.fromKey("minecraft:barrier"))
                .name(Style.DESTRUCTIVE + Style.smallCaps(Strings.text("menu.paginated-menu.close")))
                .build(), Player::closeInventory);

        onLayout(placed);
    }

    private static ItemStack arrow(String label) {
        return new ItemBuilder(Material.fromKey("minecraft:arrow"))
                .name(Style.NAV + Style.smallCaps(label))
                .build();
    }

    private static int perPage(int rows) {
        return contentSlots(rows).length;
    }

    private static int pageCount(int total, int perPage) {
        return Math.max(1, (int) Math.ceil(total / (double) perPage));
    }

    private static String pagedTitle(String base, int page, int pages) {
        if (pages <= 1) {
            return base;
        }
        int shown = Math.max(0, Math.min(page, pages - 1)) + 1;
        return base + "  " + Style.TITLE + "(" + shown + "/" + pages + ")";
    }

    private static int[] contentSlots(int rows) {
        int contentRows = Math.max(1, rows - 3);
        int[] slots = new int[contentRows * 7];
        int k = 0;
        for (int row = 1; row <= contentRows; row++) {
            for (int col = 1; col <= 7; col++) {
                slots[k++] = row * 9 + col;
            }
        }
        return slots;
    }
}
