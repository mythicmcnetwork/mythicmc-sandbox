package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.core.gui.ButtonClick;
import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.pagination.MenuPagination;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.skin.Skins;
import com.mythicmc.sandboxmc.guestbook.GuestVisit;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.mail.Mailbox;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.permission.MemberRole;
import com.mythicmc.sandboxmc.sign.SignInput;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.util.NameCache;
import com.mythicmc.sandboxmc.util.TimeAgo;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerSkin;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.network.player.ResolvableProfile;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Skins from the cached {@link Skins} entry; a miss renders a plain head and resolves off the tick, then re-renders.
 */
public final class HouseMembersMenu extends ChestMenu {

    private static final int EMPTY_SLOT = 10;
    private static final int SLOT_FILTER = 47;

    public enum Filter {
        EVERYONE(Strings.text("menu.house-members-menu.filter.everyone.label"), "#9B8BFD",
                Strings.text("menu.house-members-menu.filter.everyone.blurb")),
        MEMBERS(Strings.text("menu.house-members-menu.filter.members.label"), "#7BE05D",
                Strings.text("menu.house-members-menu.filter.members.blurb")),
        VISITORS(Strings.text("menu.house-members-menu.filter.visitors.label"), "#E8C07D",
                Strings.text("menu.house-members-menu.filter.visitors.blurb"));

        private final String label;
        private final String color;
        private final String blurb;

        Filter(String label, String color, String blurb) {
            this.label = label;
            this.color = color;
            this.blurb = blurb;
        }

        Filter next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    private final House house;
    private final Skins skins;
    private final Mailbox mail;
    private final Filter filter;
    private final int listPage;
    private final MenuPagination pagination = new MenuPagination(this, ChestLayouts.INSIDE);

    public HouseMembersMenu(House house, Skins skins, Mailbox mail, int page) {
        this(house, skins, mail, Filter.EVERYONE, page);
    }

    public HouseMembersMenu(House house, Skins skins, Mailbox mail, Filter filter, int page) {
        super(Strings.text("menu.house-members-menu.title"), ChestSize.SIX);
        this.house = house;
        this.skins = skins;
        this.mail = mail;
        this.filter = filter;
        this.listPage = page;
        setTitleFunction(player -> pagination.titleWithPages(
                MiniText.mm(Strings.text("menu.house-members-menu.title"))));
    }

    public void open(Player player) {
        display(player);
        int target = Math.min(listPage, Math.max(0, pagination.getTotalPages() - 1));
        if (target > 0) {
            pagination.setPageIndexAndRefresh(player, target);
        }
    }

    @Override
    protected void registerButtons() {
        List<Entry> entries = entries();

        if (entries.isEmpty()) {
            Lore emptyLore = new Lore();
            Strings.lines("menu.house-members-menu.empty.lore", "line", emptyLine()).forEach(emptyLore::add);
            reg(EMPTY_SLOT, new StaticButton(MenuStack.of(Material.PLAYER_HEAD,
                    MiniText.mm(Strings.text("menu.house-members-menu.empty.name")),
                    emptyLore)));
        } else {
            pagination.distribute(entries, (slot, entry) -> new EntryButton(entry), this::reg);
        }

        reg(SLOT_FILTER, new HouseTileButton(this::filterTile, this::cycleFilter));
        reg(size.bottomCenter() - 1, new HouseTileButton(
                MenuBar.back(Strings.text("menu.house-members-menu.back-to-manager")),
                p -> new HouseManageMenu().open(p)));
        reg(size.bottomCenter(), new HouseTileButton(MenuBar.close(), Player::closeInventory));
        Lore searchLore = new Lore();
        Strings.lines("menu.house-members-menu.search.lore").forEach(searchLore::add);
        reg(size.bottomCenter() + 1, new HouseTileButton(MenuStack.of(Material.SPYGLASS,
                MiniText.mm(Strings.text("menu.house-members-menu.search.name")),
                searchLore),
                this::promptSearch));
    }

    private String emptyLine() {
        return switch (filter) {
            case MEMBERS -> Strings.text("menu.house-members-menu.empty.line.members");
            case VISITORS -> Strings.text("menu.house-members-menu.empty.line.visitors");
            case EVERYONE -> Strings.text("menu.house-members-menu.empty.line.everyone");
        };
    }

    /** Members first (highest role first), then visitors most-recent first; a member who also visited appears once. */
    private List<Entry> entries() {
        Map<UUID, Entry> byUuid = new LinkedHashMap<>();
        for (UUID member : house.members().members()) {
            MemberRole role = house.members().role(member);
            byUuid.put(member, new Entry(member, NameCache.nameNow(member),
                    role == null ? MemberRole.DEFAULT : role, house.guestbook().find(member)));
        }
        for (GuestVisit visit : house.guestbook().recent()) {
            UUID uuid = parse(visit.uuid());
            if (uuid == null || byUuid.containsKey(uuid) || uuid.equals(house.owner())) {
                continue;
            }
            byUuid.put(uuid, new Entry(uuid, visit.name(), null, visit));
        }

        List<Entry> members = new ArrayList<>();
        List<Entry> visitors = new ArrayList<>();
        for (Entry entry : byUuid.values()) {
            (entry.role() == null ? visitors : members).add(entry);
        }
        members.sort(Comparator.comparingInt((Entry e) -> e.role().rank()).reversed());
        visitors.sort(Comparator.comparingLong(Entry::lastSeen).reversed());

        List<Entry> out = new ArrayList<>(members.size() + visitors.size());
        if (filter != Filter.VISITORS) {
            out.addAll(members);
        }
        if (filter != Filter.MEMBERS) {
            out.addAll(visitors);
        }
        return out;
    }

    private ItemStack filterTile() {
        Lore lore = new Lore().add("<gray>" + filter.blurb).addEmpty();
        for (Filter option : Filter.values()) {
            lore.add(option == filter
                    ? Strings.text("menu.house-members-menu.filter-tile.selected",
                            "label", "<" + option.color + ">" + option.label)
                    : Strings.text("menu.house-members-menu.filter-tile.unselected", "label", option.label));
        }
        lore.addEmpty().add(Strings.text("menu.house-members-menu.filter-tile.cta"));
        return MenuStack.of(Material.HOPPER, MiniText.mm(Strings.text("menu.house-members-menu.filter-tile.name")), lore);
    }

    private void cycleFilter(Player player) {
        // Page 0: the next filter's list is a different length.
        new HouseMembersMenu(house, skins, mail, filter.next(), 0).open(player);
    }

    /** Sign, not chat: a username is at most 16 characters and a sign line holds 16. */
    private void promptSearch(Player player) {
        SignInput.open(player, Strings.lines("menu.house-members-menu.search.sign"), text -> {
            if (text == null || text.isBlank()) {
                reopen(player);
                return;
            }
            // resolveUuid runs on a daemon thread for a cold name; hop back to the tick before touching inventories.
            NameCache.resolveUuid(text, uuid ->
                    player.scheduler().scheduleNextTick(() -> openSearched(player, text, uuid)));
        });
    }

    private void openSearched(Player player, String typed, UUID uuid) {
        if (uuid == null) {
            Msg.notFound(player, Strings.text("menu.house-members-menu.search.not-found", "name", typed));
            reopen(player);
            return;
        }
        if (uuid.equals(house.owner())) {
            Msg.cant(player, Strings.text("menu.house-members-menu.search.cannot-manage-self"));
            reopen(player);
            return;
        }
        new HouseMemberEditMenu(house, skins, mail, uuid, filter, listPage).open(player);
    }

    private void reopen(Player player) {
        new HouseMembersMenu(house, skins, mail, filter, listPage).open(player);
    }

    private ItemStack head(Entry entry, PlayerSkin skin) {
        boolean online = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(entry.uuid()) != null;
        MemberRole role = entry.role();

        Lore lore = new Lore();
        lore.add(online ? Strings.text("menu.house-members-menu.head.online")
                : Strings.text("menu.house-members-menu.head.offline"));
        lore.add(Strings.text("menu.house-members-menu.head.last-seen", "value", lastSeen(online, entry.lastSeen())));
        lore.addEmpty();
        if (role == null) {
            lore.add(Strings.text("menu.house-members-menu.head.role-visitor"));
            lore.add(Strings.text("menu.house-members-menu.head.visitor-blurb"));
        } else {
            lore.add(Strings.text("menu.house-members-menu.head.role", "role",
                    "<" + role.color() + ">" + role.label()));
            lore.add(Strings.text("menu.house-members-menu.head.functions",
                    "count", role.capabilities().size(), "total", Capability.grantableValues().size()));
        }
        if (entry.visit() != null) {
            lore.addEmpty();
            lore.add(Strings.text("menu.house-members-menu.head.visits", "count", entry.visit().visits()));
            lore.add(Strings.text("menu.house-members-menu.head.first-seen", "value",
                    TimeAgo.format(entry.visit().firstVisit())));
        }
        lore.addEmpty();
        lore.add(Strings.text("menu.house-members-menu.head.cta"));

        String color = role == null ? "#E8C07D" : role.color();
        if (skin != null) {
            return MenuStack.ofHead(new ResolvableProfile(skin)).hideFlags()
                    .name(MiniText.mm("<" + color + ">" + entry.name())).lore(lore).build();
        }
        return MenuStack.of(Material.PLAYER_HEAD, MiniText.mm("<" + color + ">" + entry.name()), lore);
    }

    private void resolveSkinLater(Player viewer, String name) {
        skins.resolve(name, skin -> {
            if (skin == null) {
                return;
            }
            // Hop back to the tick; only re-render if this members menu is still open.
            MinecraftServer.getSchedulerManager().scheduleNextTick(() -> {
                if (ChestMenuInv.getOpenMenu(viewer) == this) {
                    ChestMenuInv.rerender(viewer);
                }
            });
        });
    }

    static String lastSeen(boolean online, long lastVisit) {
        if (online) {
            return Strings.text("menu.house-members-menu.last-seen.now");
        }
        return lastVisit > 0
                ? Strings.text("menu.house-members-menu.last-seen.value", "value", TimeAgo.lastSeen(lastVisit))
                : Strings.text("menu.house-members-menu.last-seen.never");
    }

    private static UUID parse(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException | NullPointerException e) {
            return null;
        }
    }

    private record Entry(UUID uuid, String name, MemberRole role, GuestVisit visit) {
        long lastSeen() {
            return visit == null ? 0L : visit.lastVisit();
        }
    }

    private final class EntryButton implements ChestButton {
        private final Entry entry;

        private EntryButton(Entry entry) {
            this.entry = entry;
        }

        @Override
        public ItemStack renderButton(Player player) {
            PlayerSkin skin = skins.cached(entry.name());
            if (skin == null) {
                resolveSkinLater(player, entry.name());
            }
            return head(entry, skin);
        }

        @Override
        public void clickButton(Player player, ButtonClick click) {
            new HouseMemberEditMenu(house, skins, mail, entry.uuid(), filter,
                    pagination.getPageIndex()).open(player);
        }
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.OPEN_MENU);
    }
}
