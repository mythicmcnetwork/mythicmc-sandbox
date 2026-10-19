package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.editor.MenuButton;
import com.mythicmc.sandboxmc.house.HouseVisits;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.house.PublicListing;
import com.mythicmc.sandboxmc.house.PublishState;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.text.Text;
import com.mythicmc.sandboxmc.util.NameCache;
import com.mythicmc.sandboxmc.util.Worlds;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * The rail owns column 0, so this menu drives its own paging: MenuList puts its previous-page button at slot 45.
 */
public final class BrowseMenu extends ChestMenu {

    private static final int[] RAIL = {0, 9, 18, 27, 36, 45};
    private static final int[] DIVIDER = {1, 10, 19, 28, 37, 46};
    private static final int[] CONTENT = {
            2, 3, 4, 5, 6, 7, 8,
            11, 12, 13, 14, 15, 16, 17,
            20, 21, 22, 23, 24, 25, 26,
            29, 30, 31, 32, 33, 34, 35,
            38, 39, 40, 41, 42, 43, 44,
    };
    private static final int SLOT_PREV = 47;
    private static final int SLOT_CLOSE = 49;
    private static final int SLOT_NEXT = 51;

    private final HouseManager houses;
    private final List<PublicListing> all;
    private final long now;
    private final BrowseTab selected; // null = everything
    private final int page;

    public BrowseMenu(HouseManager houses, List<PublicListing> all, long now) {
        this(houses, all, now, null, 0);
    }

    private BrowseMenu(HouseManager houses, List<PublicListing> all, long now,
                       BrowseTab selected, int page) {
        super(selected == null ? Strings.text("menu.browse-menu.title.default")
                : Strings.text("menu.browse-menu.title.selected", "tab", selected.display()), ChestSize.SIX);
        this.houses = houses;
        this.all = all;
        this.now = now;
        this.selected = selected;
        this.page = page;
    }

    public void open(Player player) {
        display(player);
    }

    private List<PublicListing> rows() {
        return selected == null ? BrowseTab.everything(all) : selected.select(all, now);
    }

    private int pageCount(int total) {
        return Math.max(1, (total + CONTENT.length - 1) / CONTENT.length);
    }

    @Override
    protected void registerButtons() {
        BrowseTab[] mains = BrowseTab.values();
        for (int i = 0; i < mains.length && i < RAIL.length; i++) {
            BrowseTab main = mains[i];
            reg(RAIL[i], new MenuButton(() -> railTile(main), (p, c) -> pick(p, main)));
        }
        for (int slot : DIVIDER) {
            reg(slot, new StaticButton(MenuStack.of(Material.GRAY_STAINED_GLASS_PANE,
                    MiniText.mm("<dark_gray>|"), new Lore())));
        }

        List<PublicListing> rows = rows();
        int pages = pageCount(rows.size());
        int current = Math.min(page, pages - 1);
        if (rows.isEmpty()) {
            reg(CONTENT[16], new StaticButton(MenuStack.of(Material.BARRIER,
                    MiniText.mm(Strings.text("menu.browse-menu.empty.name")),
                    new Lore().wrap("<gray>" + (selected == null
                            ? Strings.text("menu.browse-menu.empty.no-selection")
                            : selected.emptyLine())))));
        } else {
            int from = current * CONTENT.length;
            for (int i = 0; i < CONTENT.length && from + i < rows.size(); i++) {
                PublicListing listing = rows.get(from + i);
                reg(CONTENT[i], new MenuButton(() -> tile(listing), (p, c) -> visit(p, listing)));
            }
        }

        if (current > 0) {
            reg(SLOT_PREV, new MenuButton(
                    () -> MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("menu.browse-menu.previous-page")),
                            new Lore().add(Strings.text("menu.browse-menu.page-indicator",
                                    "page", current, "total", pages))),
                    (p, c) -> turn(p, current - 1)));
        }
        if (current < pages - 1) {
            reg(SLOT_NEXT, new MenuButton(
                    () -> MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("menu.browse-menu.next-page")),
                            new Lore().add(Strings.text("menu.browse-menu.page-indicator",
                                    "page", current + 2, "total", pages))),
                    (p, c) -> turn(p, current + 1)));
        }
        reg(SLOT_CLOSE, new MenuButton(
                () -> MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text("menu.browse-menu.close")), new Lore()),
                (p, c) -> p.closeInventory()));
    }

    private ItemStack railTile(BrowseTab main) {
        boolean active = main == selected;
        int count = main.select(all, now).size();
        Lore lore = new Lore();
        lore.wrap("<gray>" + main.blurb());
        if (!main.holds().isEmpty()) {
            StringBuilder holds = new StringBuilder();
            main.holds().forEach(category -> holds.append(holds.isEmpty() ? "" : "<gray>, ")
                    .append("<").append(category.color()).append(">").append(category.display()));
            lore.addEmpty().add(Strings.text("menu.browse-menu.rail-tile.holds", "list", holds));
        }
        lore.addEmpty();
        lore.add(Strings.text(count == 1 ? "menu.browse-menu.rail-tile.count.one" : "menu.browse-menu.rail-tile.count.many",
                "count", count));
        lore.addEmpty();
        if (active) {
            lore.add(Strings.text("menu.browse-menu.rail-tile.showing"));
        } else if (count == 0) {
            lore.add(Strings.text("menu.browse-menu.rail-tile.empty"));
        } else {
            lore.add(Strings.text("menu.browse-menu.rail-tile.cta"));
        }
        var stack = MenuStack.of(main.icon())
                .name(MiniText.mm("<" + main.color() + ">" + main.symbol() + " " + main.display()))
                .lore(lore);
        if (active) {
            stack.glowing();
        }
        return stack.build();
    }

    private static ItemStack tile(PublicListing listing) {
        String owner = NameCache.nameNow(listing.owner());
        Lore lore = new Lore()
                .add(Strings.text("menu.browse-menu.tile.by", "owner",
                        owner != null ? owner : Strings.text("menu.browse-menu.a-builder")))
                .add("<" + listing.category().color() + ">" + listing.category().symbol()
                        + " " + listing.category().display());
        if (listing.featured()) {
            lore.add(Strings.text("menu.browse-menu.tile.featured"));
        }
        if (listing.staffPick()) {
            lore.add(Strings.text("menu.browse-menu.tile.staff-pick"));
        }
        lore.addEmpty()
                .add(Strings.text("menu.browse-menu.tile.stars", "count", listing.stars()))
                .add(Strings.text("menu.browse-menu.tile.visitors", "count", listing.visits()))
                .addEmpty()
                .add(Strings.text("menu.browse-menu.tile.cta"));
        var stack = MenuStack.of(listing.icon()).hideFlags()
                .name(Text.color((listing.featured() ? "#FFD65C" : "#A9E8FF") + listing.name()))
                .lore(lore);
        if (listing.featured()) {
            stack.glowing();
        }
        return stack.build();
    }

    private void pick(Player player, BrowseTab main) {
        Sounds.click(player);
        new BrowseMenu(houses, all, now, main == selected ? null : main, 0).open(player);
    }

    private void turn(Player player, int toPage) {
        Sounds.click(player);
        new BrowseMenu(houses, all, now, selected, toPage).open(player);
    }

    private void visit(Player player, PublicListing listing) {
        HouseVisits.prepare(player, houses, listing.owner(), listing.slot(), house -> {
            // Spam-click on the sandbox just entered: close and do nothing so the teleport and owner ping don't re-
            // fire.
            if (player.getInstance() == house.instance()) {
                player.closeInventory();
                return;
            }
            // Re-check live: staff may have unpublished the sandbox since the scan snapshot.
            PublishState publish = house.settings().publish();
            boolean owner = listing.owner().equals(player.getUuid());
            if (!owner && !com.mythicmc.sandboxmc.permission.AdminMode.isActive(player)
                    && !publish.isPublic()) {
                Msg.cant(player, Strings.text("menu.browse-menu.no-longer-public"));
                player.closeInventory();
                return;
            }

            String ownerName = NameCache.nameNow(listing.owner());
            Worlds.send(player, house.instance(), house.arrival(player, house.visitorSpawn()));
            player.closeInventory();
            Msg.teleport(player, Strings.text("menu.browse-menu.now-visiting", "owner",
                    ownerName != null ? ownerName : Strings.text("menu.browse-menu.a-builder")));
        });
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.open("public sandbox discovery, the point of it is that anyone browses");
    }
}
