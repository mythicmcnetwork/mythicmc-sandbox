package com.mythicmc.sandboxmc.menu;

import module java.base;

import com.mythicmc.sandboxmc.SandboxServices;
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
import com.mythicmc.sandboxmc.house.HouseManager;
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
import org.jetbrains.annotations.Nullable;
import org.slf4j.LoggerFactory;

/**
 * The members and guestbook list of the sandbox you stand in. Skins come from the cached {@link Skins} entry; a miss
 * renders a plain head and resolves off the tick, then re-renders.
 */
public final class MembersEditor extends ChestMenu {

    private static final int EMPTY_SLOT = 10;
    private static final int SLOT_FILTER = 47;
    private static final String VISITOR_COLOR = "#E8C07D";

    private static HouseManager houses;
    private static Skins skins;
    private static Mailbox mail;

    enum Filter {
        EVERYONE("#9B8BFD"), MEMBERS("#7BE05D"), VISITORS("#E8C07D");

        final String color;

        Filter(String color) {
            this.color = color;
        }

        String key(String part) {
            return "menu.house-members-menu.filter." + name().toLowerCase() + "." + part;
        }

        Filter next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    /** {@code role} is null for a visitor who is not a member. */
    private record Entry(UUID uuid, String name, @Nullable MemberRole role, @Nullable GuestVisit visit) {
        long lastSeen() {
            return visit == null ? 0L : visit.lastVisit();
        }
    }

    private final House house;
    private final Filter filter;
    private final int listPage;
    private final MenuPagination pagination = new MenuPagination(this, ChestLayouts.INSIDE);

    MembersEditor(House house, Filter filter, int page) {
        super(Strings.text("menu.house-members-menu.title"), ChestSize.SIX);
        this.house = house;
        this.filter = filter;
        this.listPage = page;
        setTitleFunction(player -> pagination.titleWithPages(MiniText.mm(Strings.text("menu.house-members-menu.title"))));
    }

    public static void init(HouseManager houses, Skins skins, Mailbox mail) {
        MembersEditor.houses = houses;
        MembersEditor.skins = skins;
        MembersEditor.mail = mail;
    }

    static Mailbox mail() {
        return mail;
    }

    public static void open(Player player) {
        House house = houses.byInstance(player.getInstance());
        if (house == null) {
            Msg.cant(player, Strings.text("menu.members-editor.not-standing-in-house"));
        } else if (!SandboxServices.canManage(player, house)) {
            Msg.cant(player, Strings.text("menu.members-editor.not-owner"));
        } else {
            new MembersEditor(house, Filter.EVERYONE, 0).show(player);
        }
    }

    void show(Player player) {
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
            String line = Strings.text("menu.house-members-menu.empty.line." + filter.name().toLowerCase());
            reg(EMPTY_SLOT, new StaticButton(MenuBar.tile(Material.PLAYER_HEAD,
                    Strings.text("menu.house-members-menu.empty.name"),
                    MenuBar.lines(Strings.lines("menu.house-members-menu.empty.lore", "line", line).toArray(String[]::new)))));
        } else {
            pagination.distribute(entries, (slot, entry) -> new TileButton(
                    viewer -> head(this, viewer, entry.name(), entry.role(),
                            profile("menu.house-members-menu.head", entry.uuid(), entry.role(), entry.visit())
                                    .addEmpty().add(Strings.text("menu.house-members-menu.head.cta"))),
                    (p, c) -> new HouseMemberEditMenu(house, entry.uuid(), filter, pagination.getPageIndex()).open(p)),
                    this::reg);
        }

        reg(SLOT_FILTER, TileButton.any(this::filterTile,
                // Page 0: the next filter's list is a different length.
                p -> new MembersEditor(house, filter.next(), 0).show(p)));
        reg(size.bottomCenter() - 1, TileButton.any(MenuBar.back(Strings.text("menu.house-members-menu.back-to-manager")),
                p -> new HouseManageMenu().open(p)));
        reg(size.bottomCenter(), TileButton.any(MenuBar.close(), Player::closeInventory));
        reg(size.bottomCenter() + 1, TileButton.any(MenuBar.tile(Material.SPYGLASS,
                Strings.text("menu.house-members-menu.search.name"),
                MenuBar.lines(Strings.lines("menu.house-members-menu.search.lore").toArray(String[]::new))),
                this::promptSearch));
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
            UUID uuid = parse(visit);
            if (uuid != null && !uuid.equals(house.owner())) {
                byUuid.putIfAbsent(uuid, new Entry(uuid, visit.name(), null, visit));
            }
        }
        Stream<Entry> members = byUuid.values().stream().filter(e -> e.role() != null)
                .sorted(Comparator.comparingInt((Entry e) -> e.role().rank()).reversed());
        Stream<Entry> visitors = byUuid.values().stream().filter(e -> e.role() == null)
                .sorted(Comparator.comparingLong(Entry::lastSeen).reversed());
        return switch (filter) {
            case EVERYONE -> Stream.concat(members, visitors).toList();
            case MEMBERS -> members.toList();
            case VISITORS -> visitors.toList();
        };
    }

    /** A hand-edited guestbook can hold a bad uuid; that entry is left out of the list. */
    private static UUID parse(GuestVisit visit) {
        try {
            return UUID.fromString(visit.uuid());
        } catch (IllegalArgumentException | NullPointerException e) {
            LoggerFactory.getLogger(MembersEditor.class)
                    .warn("members list: skipping guestbook entry {} with bad uuid {}", visit.name(), visit.uuid());
            return null;
        }
    }

    private ItemStack filterTile() {
        Lore lore = new Lore().add("<gray>" + Strings.text(filter.key("blurb"))).addEmpty();
        for (Filter option : Filter.values()) {
            String label = Strings.text(option.key("label"));
            lore.add(option == filter
                    ? Strings.text("menu.house-members-menu.filter-tile.selected", "label", "<" + option.color + ">" + label)
                    : Strings.text("menu.house-members-menu.filter-tile.unselected", "label", label));
        }
        lore.addEmpty().add(Strings.text("menu.house-members-menu.filter-tile.cta"));
        return MenuBar.tile(Material.HOPPER, Strings.text("menu.house-members-menu.filter-tile.name"), lore);
    }

    /** Sign, not chat: a username is at most 16 characters and a sign line holds 16. */
    private void promptSearch(Player player) {
        SignInput.open(player, Strings.lines("menu.house-members-menu.search.sign"), text -> {
            if (text == null || text.isBlank()) {
                new MembersEditor(house, filter, listPage).show(player);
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
            new MembersEditor(house, filter, listPage).show(player);
        } else if (uuid.equals(house.owner())) {
            Msg.cant(player, Strings.text("menu.house-members-menu.search.cannot-manage-self"));
            new MembersEditor(house, filter, listPage).show(player);
        } else {
            new HouseMemberEditMenu(house, uuid, filter, listPage).open(player);
        }
    }

    /**
     * Who someone is to this sandbox: online, last seen, role and visits. Shared by the list's heads and the member
     * editor's subject; {@code prefix} picks whose strings.
     */
    static Lore profile(String prefix, UUID uuid, @Nullable MemberRole role, @Nullable GuestVisit visit) {
        boolean online = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(uuid) != null;
        long lastVisit = visit == null ? 0L : visit.lastVisit();
        String seen = online ? Strings.text("menu.house-members-menu.last-seen.now")
                : lastVisit > 0 ? Strings.text("menu.house-members-menu.last-seen.value", "value", TimeAgo.lastSeen(lastVisit))
                : Strings.text("menu.house-members-menu.last-seen.never");
        Lore lore = MenuBar.lines(Strings.text(prefix + (online ? ".online" : ".offline")),
                Strings.text(prefix + ".last-seen", "value", seen), "");
        if (role == null) {
            lore.add(Strings.text(prefix + ".role-visitor")).add(Strings.text(prefix + ".visitor-blurb"));
        } else {
            lore.add(Strings.text(prefix + ".role", "role", "<" + role.color() + ">" + role.label()))
                    .add(Strings.text(prefix + ".functions", "count", role.capabilities().size(),
                            "total", Capability.grantableValues().size()));
        }
        if (visit != null) {
            lore.addEmpty()
                    .add(Strings.text(prefix + ".visits", "count", visit.visits()))
                    .add(Strings.text(prefix + ".first-seen", "value", TimeAgo.format(visit.firstVisit())));
        }
        return lore;
    }

    /** A head in the role's colour; a skin not cached yet resolves off the tick and re-renders {@code menu}. */
    static ItemStack head(ChestMenu menu, Player viewer, String name, @Nullable MemberRole role, Lore lore) {
        String title = "<" + (role == null ? VISITOR_COLOR : role.color()) + ">" + name;
        PlayerSkin skin = skins.cached(name);
        if (skin != null) {
            return MenuStack.ofHead(new ResolvableProfile(skin)).hideFlags().name(MiniText.mm(title)).lore(lore).build();
        }
        skins.resolve(name, resolved -> {
            if (resolved != null) {
                // Hop back to the tick; only re-render if that menu is still open.
                MinecraftServer.getSchedulerManager().scheduleNextTick(() -> {
                    if (ChestMenuInv.getOpenMenu(viewer) == menu) {
                        ChestMenuInv.rerender(viewer);
                    }
                });
            }
        });
        return MenuBar.tile(Material.PLAYER_HEAD, title, lore);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.OPEN_MENU);
    }
}
