package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.house.HouseVisits;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.house.PublicListing;
import com.mythicmc.sandboxmc.house.PublishState;
import com.mythicmc.sandboxmc.permission.AdminMode;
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
    /** Five rows of seven, right of the rail and its divider. */
    private static final int PER_PAGE = 35;

    private static int content(int i) {
        return 2 + i / 7 * 9 + i % 7;
    }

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

    @Override
    protected void registerButtons() {
        BrowseTab[] mains = BrowseTab.values();
        for (int i = 0; i < mains.length && i < RAIL.length; i++) {
            BrowseTab main = mains[i];
            reg(RAIL[i], TileButton.any(() -> railTile(main), p -> pick(p, main)));
        }
        for (int slot : RAIL) {
            reg(slot + 1, new StaticButton(MenuBar.tile(Material.GRAY_STAINED_GLASS_PANE, "<dark_gray>|", new Lore())));
        }
        List<PublicListing> rows = rows();
        int pages = Math.max(1, (rows.size() + PER_PAGE - 1) / PER_PAGE);
        int current = Math.min(page, pages - 1);
        if (rows.isEmpty()) {
            reg(content(16), new StaticButton(MenuBar.tile(Material.BARRIER, Strings.text("menu.browse-menu.empty.name"),
                    MenuBar.wrapped("<gray>" + (selected == null
                            ? Strings.text("menu.browse-menu.empty.no-selection") : selected.emptyLine())))));
        }
        int from = current * PER_PAGE;
        for (int i = 0; i < PER_PAGE && from + i < rows.size(); i++) {
            PublicListing listing = rows.get(from + i);
            reg(content(i), TileButton.any(() -> tile(listing), p -> visit(p, listing)));
        }
        if (current > 0) {
            reg(47, pageArrow("menu.browse-menu.previous-page", current - 1, pages));
        }
        if (current < pages - 1) {
            reg(51, pageArrow("menu.browse-menu.next-page", current + 1, pages));
        }
        reg(49, TileButton.any(MenuBar.tile(Material.BARRIER, Strings.text("menu.browse-menu.close"), new Lore()),
                Player::closeInventory));
    }

    private TileButton pageArrow(String nameKey, int toPage, int pages) {
        return TileButton.any(MenuBar.tile(Material.ARROW, Strings.text(nameKey),
                        MenuBar.lines(Strings.text("menu.browse-menu.page-indicator", "page", toPage + 1, "total", pages))),
                p -> {
                    Sounds.click(p);
                    new BrowseMenu(houses, all, now, selected, toPage).open(p);
                });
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
        return MenuBar.tile(main.icon(), "<" + main.color() + ">" + main.symbol() + " " + main.display(), lore, active);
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
            if (!owner && !AdminMode.isActive(player)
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
