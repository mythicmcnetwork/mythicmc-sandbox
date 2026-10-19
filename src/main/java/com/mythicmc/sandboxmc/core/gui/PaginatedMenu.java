package com.mythicmc.sandboxmc.core.gui;

import com.mythicmc.sandboxmc.core.text.Text;
import com.mythicmc.sandboxmc.core.text.CoreStrings;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * A {@link Menu} that lays a list of {@link Button}s across the content area and pages through
 * it, the Minestom port of anubis-gui's PaginatedMenu. Content fills the inner rows only (top
 * buffer row and bottom control row stay clear). Page arrows live in the bottom corners; Back
 * and Close stay centred so players never confuse paging with going back.
 */
public abstract class PaginatedMenu extends Menu {

    private final String baseTitle;
    private final int[] contentSlots;
    private int page;

    protected PaginatedMenu(Player viewer, String title, int rows) {
        super(viewer, title, Math.max(3, Math.min(rows, 6)));
        this.baseTitle = title;
        // fillEdges() returns a constant per subclass, so calling it here is safe.
        this.contentSlots = fillEdges() ? edgeSlots() : innerSlots();
    }

    /**
     * UGC layout (auction house, player shops): items fill the outer edges and the top row,
     * everything except the bottom control row and the buffer row directly above it. That is
     * 36 entries a page on a 6-row menu.
     */
    private int[] edgeSlots() {
        int count = (rows() - 2) * 9;
        int[] slots = new int[count];
        for (int i = 0; i < count; i++) {
            slots[i] = i;
        }
        return slots;
    }

    /**
     * Feature-menu layout (pickers and lists): never touch the borders. Content fills
     * the inner grid only, rows 1..(rows-3) by columns 1..7. That is 21 slots on a 6-row menu.
     */
    private int[] innerSlots() {
        int lastContentRow = rows() - 3;
        int rowsOfContent = Math.max(0, lastContentRow);
        int[] slots = new int[rowsOfContent * 7];
        int i = 0;
        for (int r = 1; r <= lastContentRow; r++) {
            for (int c = 1; c <= 7; c++) {
                slots[i++] = r * 9 + c;
            }
        }
        return slots;
    }

    /**
     * Whether content may fill the outer edges and top row (UGC menus only). The bottom control
     * row is always reserved regardless. Default false (centred).
     */
    protected boolean fillEdges() {
        return false;
    }

    /**
     * Fold the current page into the window title, staying inside the base title's colour (no
     * second colour, per the guide) and small-capping the suffix so it reads as part of the
     * title. Page turns reopen the window so this takes effect.
     */
    @Override
    protected String renderTitle() {
        return baseTitle + " " + Text.smallCaps(CoreStrings.text(viewer, "gui.page-title", "page", page + 1));
    }

    /** All entries to page through (recomputed each build so state stays fresh). */
    protected abstract List<Button> entries();

    /** Optional hook to decorate fixed slots (sort, search, info). Default no-op. */
    protected void header() {
    }

    /**
     * The tile to show, centred, when there are no entries at all (an empty list or a search
     * that matched nothing). Return null to show a bare empty grid.
     */
    protected Button emptyButton() {
        return null;
    }

    /** The central content slot, where the empty-state tile sits (column 4, middle content row). */
    private int centerSlot() {
        return ((rows() - 2) / 2) * 9 + 4;
    }

    /** Where Back should go. Default closes; override to return to a parent menu. */
    protected void onBack() {
        viewer.closeInventory();
    }

    /** Name shown after "Go back to" on the Back button. */
    protected String backName() {
        return CoreStrings.text(viewer, "gui.menu");
    }

    /** Whether to show a Back button. Root menus (no parent) show only Close. */
    protected boolean showBack() {
        return true;
    }

    protected int page() {
        return page;
    }

    @Override
    protected final void build() {
        header();
        List<Button> all = entries();
        if (all.isEmpty()) {
            Button empty = emptyButton();
            if (empty != null) {
                set(centerSlot(), empty.item(), empty.onClick());
            }
            if (showBack()) {
                placeBack(backName(), this::onBack);
            }
            placeClose();
            return;
        }
        int perPage = contentSlots.length;
        int maxPage = Math.max(0, (all.size() - 1) / perPage);
        if (page > maxPage) {
            page = maxPage;
        }
        int start = page * perPage;
        for (int i = 0; i < perPage; i++) {
            int index = start + i;
            if (index >= all.size()) {
                break;
            }
            Button button = all.get(index);
            set(contentSlots[i], button.item(), button.onClick());
        }

        // Page turns are the guide's page buttons: a FLOWER_BANNER_PATTERN named for the direction
        // with the arrow glyph on the side it points, and a single grey "To (x/y)" lore line. They
        // play the page-turn sound and reopen (not refresh) so the title's page number updates. The
        // target is the 1-based page the arrow leads to (current page is page + 1).
        int pages = maxPage + 1;
        if (page > 0) {
            int target = page; // previous page, 1-based
            set(slotPrev(), Items.of(Material.FLOWER_BANNER_PATTERN)
                            .name(CoreStrings.text(viewer, "gui.previous-page"))
                            .lore(CoreStrings.text(viewer, "gui.page-target", "page", target, "pages", pages))
                            .clean().build(),
                    t -> {
                        page--;
                        open();
                    });
        }
        if (page < maxPage) {
            int target = page + 2; // next page, 1-based
            set(slotNext(), Items.of(Material.FLOWER_BANNER_PATTERN)
                            .name(CoreStrings.text(viewer, "gui.next-page"))
                            .lore(CoreStrings.text(viewer, "gui.page-target", "page", target, "pages", pages))
                            .clean().build(),
                    t -> {
                        page++;
                        open();
                    });
        }
        if (showBack()) {
            placeBack(backName(), this::onBack);
        }
        placeClose();
    }
}
