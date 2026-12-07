package com.mythicmc.sandboxmc.menu;

import module java.base;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.signui.SignUX;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.engine.StatService;
import com.mythicmc.sandboxmc.hologram.HologramEntity;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.perf.EntityLimits;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.util.NameCache;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

/**
 * Every list of a sandbox's stat keys: the stats overview, stat management, leaderboards and the picker for a new
 * leaderboard hologram.
 */
public final class StatsEditor extends ChestMenu {

    // Allowed key characters mirror the placeholder pattern %stat_<key>% so a created key resolves.
    private static final String KEY_CHARS = "[a-zA-Z0-9_]+";

    sealed interface Mode {
        /** {@code owner} adds the manage tile and opens the stat editor on click. */
        record Stats(UUID viewer, boolean owner) implements Mode {}

        record Manage() implements Mode {}

        record Leaderboards() implements Mode {}

        record HologramPick() implements Mode {}
    }

    private final House house;
    private final Mode mode;
    private final MenuList<String> list =
            new MenuList<>(this, ChestLayouts.INSIDE, key -> TileButton.any(() -> tile(key), p -> click(p, key)));

    StatsEditor(House house, Mode mode) {
        super(Strings.text(switch (mode) {
            case Mode.Stats _ -> "menu.stats-menu.title";
            case Mode.Manage _ -> "menu.stat-manage-menu.title";
            case Mode.Leaderboards _ -> "menu.leaderboards-menu.title";
            case Mode.HologramPick _ -> "menu.leaderboard-stat-pick-menu.title";
        }));
        this.house = house;
        this.mode = mode;
    }

    public static void openStats(Player player) {
        open(player, house -> stats(house, player.getUuid()));
    }

    public static void openLeaderboards(Player player) {
        open(player, house -> new StatsEditor(house, new Mode.Leaderboards()));
    }

    private static void open(Player player, Function<House, StatsEditor> menu) {
        House house = SandboxServices.houses().byInstance(player.getInstance());
        if (house == null) {
            Sounds.fail(player);
            return;
        }
        menu.apply(house).display(player);
    }

    static StatsEditor stats(House house, UUID viewer) {
        Player online = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(viewer);
        boolean owner = online != null ? Access.can(online, Capability.SCRIPTING) : SandboxServices.canManage(viewer, house);
        return new StatsEditor(house, new Mode.Stats(viewer, owner));
    }

    static void openHologramPick(Player player, House house) {
        if (SandboxServices.stats().keys(house).isEmpty()) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("menu.leaderboard-stat-pick-menu.no-stats"));
            return;
        }
        new StatsEditor(house, new Mode.HologramPick()).display(player);
    }

    @Override
    protected void registerButtons() {
        List<String> keys = new ArrayList<>(SandboxServices.stats().keys(house));
        keys.sort(mode instanceof Mode.HologramPick ? Comparator.naturalOrder() : String.CASE_INSENSITIVE_ORDER);
        list.distribute(keys, this::reg);

        switch (mode) {
            case Mode.Stats s -> {
                if (s.owner()) {
                    reg(size.minus(2), TileButton.any(MenuBar.tile(Material.WRITABLE_BOOK,
                            Strings.text("menu.stats-menu.manage.title"),
                            MenuBar.wrapped(Strings.text("menu.stats-menu.manage.lore"), "",
                                    Strings.text("menu.stats-menu.manage.click"))),
                            p -> new StatsEditor(house, new Mode.Manage()).display(p)));
                }
            }
            case Mode.Manage _ -> reg(size.minus(2), TileButton.any(MenuBar.tile(Material.NETHER_STAR,
                    Strings.text("menu.stat-manage-menu.create.title"),
                    MenuBar.wrapped(Strings.text("menu.stat-manage-menu.create.lore"), "",
                            Strings.text("menu.stat-manage-menu.create.click"))), this::promptCreate));
            case Mode.Leaderboards _, Mode.HologramPick _ -> {
            }
        }

        reg(size.bottomCenter() - 1, TileButton.any(MenuBar.arrow(Strings.text(switch (mode) {
            case Mode.Stats _ -> "menu.stats-menu.back";
            case Mode.Manage _ -> "menu.stat-manage-menu.back";
            case Mode.Leaderboards _ -> "menu.leaderboards-menu.back";
            case Mode.HologramPick _ -> "menu.leaderboard-stat-pick-menu.back";
        })), this::back));
        reg(size.bottomCenter(), TileButton.any(MenuBar.close(), Player::closeInventory));
    }

    private ItemStack tile(String key) {
        StatService stats = SandboxServices.stats();
        String total = StatFormat.format(stats.getGlobal(house, key, 0));
        Lore lore = switch (mode) {
            case Mode.Stats s -> {
                Lore l = MenuBar.lines("", Strings.text("menu.stats-menu.stat.total", "value", total),
                        Strings.text("menu.stats-menu.stat.mine", "value",
                                StatFormat.format(stats.get(s.viewer(), house, key, 0))));
                yield s.owner() ? l.addEmpty().add(Strings.text("menu.stats-menu.stat.click")) : l;
            }
            case Mode.Manage _ -> MenuBar.lines("", Strings.text("menu.stat-manage-menu.stat.total", "value", total), "",
                    Strings.text("menu.stat-manage-menu.stat.click"));
            case Mode.Leaderboards _ -> leaderLore(stats.topPlayers(house, key, 1));
            case Mode.HologramPick _ -> MenuBar.wrapped(
                    Strings.text("menu.leaderboard-stat-pick-menu.tile.description"), "",
                    Strings.text("menu.leaderboard-stat-pick-menu.tile.cta"));
        };
        return MenuBar.tile(StatFormat.icon(key), (mode instanceof Mode.HologramPick ? "<white>" : "<#c43fd1>") + key, lore);
    }

    private static Lore leaderLore(List<Map.Entry<UUID, Double>> top) {
        Lore lore = new Lore().addEmpty();
        if (top.isEmpty()) {
            lore.add(Strings.text("menu.leaderboards-menu.tile.empty"));
        } else {
            lore.add(Strings.text("menu.leaderboards-menu.tile.leader", "name", nameOf(top.getFirst().getKey())));
            lore.add(Strings.text("menu.leaderboards-menu.tile.value", "value", StatFormat.format(top.getFirst().getValue())));
        }
        return lore.addEmpty().add(Strings.text("menu.leaderboards-menu.tile.cta"));
    }

    private void click(Player player, String key) {
        switch (mode) {
            case Mode.Stats s -> {
                if (s.owner()) {
                    new StatEditMenu(house, key).open(player);
                }
            }
            case Mode.Manage _ -> new StatEditMenu(house, key).open(player);
            case Mode.Leaderboards _ -> new StatLeaderboardMenu(house, key).open(player);
            case Mode.HologramPick _ -> placeLeaderboard(player, key);
        }
    }

    private void back(Player player) {
        switch (mode) {
            case Mode.Stats _, Mode.Leaderboards _ -> new HouseManageMenu().open(player);
            case Mode.Manage _ -> stats(house, house.owner()).display(player);
            case Mode.HologramPick _ -> new HologramCreateMenu().open(player);
        }
    }

    static String nameOf(UUID uuid) {
        Player online = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(uuid);
        return online != null ? online.getUsername() : NameCache.nameNow(uuid);
    }

    private void promptCreate(Player player) {
        SignUX.display(player, SignUX.inputLines(Strings.text("menu.stat-manage-menu.prompt.key-label")), inputs -> {
            String key = (inputs[0] == null ? "" : inputs[0]).trim().toLowerCase(Locale.ROOT).replace(' ', '_');
            if (!key.matches(KEY_CHARS)) {
                Sounds.fail(player);
                reload().display(player);
                return;
            }
            String[] valueSign = {"0", SignUX.UNDERLINE, Strings.text("menu.stat-manage-menu.prompt.value-label"), ""};
            SignUX.display(player, valueSign, valueInputs -> {
                double value;
                try {
                    value = Double.parseDouble(valueInputs[0] == null ? "0" : valueInputs[0].trim());
                } catch (NumberFormatException e) {
                    Sounds.fail(player);
                    reload().display(player);
                    return;
                }
                SandboxServices.stats().setGlobal(house, key, value); // also ensureRegisters the placeholder family
                Sounds.success(player);
                Msg.changed(player, Msg.SUCCESS, "menu.stat-manage-menu.feedback.subject",
                        "menu.stat-manage-menu.feedback.created",
                        "key", MiniText.escape(key), "value", StatFormat.format(value));
                new StatEditMenu(house, key).open(player);
            });
        });
    }

    private void placeLeaderboard(Player player, String key) {
        Instance instance = player.getInstance();
        if (SandboxServices.editableHouse(player, Capability.DECOR) == null) {
            Sounds.fail(player);
            return;
        }
        if (EntityLimits.hologramsFull(instance)) {
            Sounds.fail(player);
            Msg.fail(player, Strings.text("menu.leaderboard-stat-pick-menu.hologram-limit",
                    "limit", EntityLimits.MAX_HOLOGRAMS));
            return;
        }
        // Make sure the %stat_top_<n>_<key>% tokens exist so the hologram renders them per viewer.
        SandboxServices.stats().ensureRegistered(key);
        HologramEntity holo = new HologramEntity();
        holo.hologram().setLines(LeaderboardHologramPreset.lines(key, LeaderboardHologramPreset.randomColor()));
        holo.setInstance(instance, player.getPosition()).thenRun(holo::placeHologram);
        Sounds.success(player);
        Msg.changed(player, Msg.SUCCESS, "menu.leaderboard-stat-pick-menu.feedback.subject",
                "menu.leaderboard-stat-pick-menu.feedback.created", "key", MiniText.escape(key));
        new HologramMenu(holo).open(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
