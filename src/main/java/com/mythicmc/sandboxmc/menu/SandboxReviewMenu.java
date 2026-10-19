package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.layout.ChestLayouts;
import com.mythicmc.sandboxmc.core.gui.listing.MenuList;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.engine.editor.MenuButton;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.house.PendingReview;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.rank.Staff;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.util.NameCache;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;

public final class SandboxReviewMenu extends ChestMenu {

    private final HouseManager houses;
    private final Staff staff;
    private final List<PendingReview> pending;
    private final MenuList<PendingReview> list;

    public SandboxReviewMenu(HouseManager houses, Staff staff, List<PendingReview> pending) {
        super(Strings.text("menu.sandbox-review-menu.title"));
        this.houses = houses;
        this.staff = staff;
        this.pending = pending;
        this.list = new MenuList<PendingReview>(this, ChestLayouts.INSIDE,
                entry -> new MenuButton(() -> tile(entry), (p, c) -> openEntry(p, entry)))
                .withSearch(PendingReview::name);
    }

    public void open(Player player) {
        display(player);
    }

    public static void openFor(Player player, HouseManager houses, Staff staff) {
        if (!staff.isMod(player)) {
            Msg.cant(player, Strings.text("menu.sandbox-review-menu.staff-only"));
            return;
        }
        Thread.startVirtualThread(() -> {
            List<PendingReview> queue = houses.pendingReview();
            player.scheduler().scheduleNextTick(() -> {
                if (player.isOnline()) {
                    new SandboxReviewMenu(houses, staff, queue).open(player);
                }
            });
        });
    }

    public static void notifyQueue(Player player, HouseManager houses, Staff staff) {
        if (!staff.isMod(player)) {
            return;
        }
        Thread.startVirtualThread(() -> {
            int waiting = houses.pendingReview().size();
            if (waiting == 0) {
                return;
            }
            player.scheduler().scheduleNextTick(() -> {
                if (player.isOnline()) {
                    Msg.info(player, Strings.text(waiting == 1
                            ? "menu.sandbox-review-menu.queue-notify.one"
                            : "menu.sandbox-review-menu.queue-notify.many", "count", waiting));
                }
            });
        });
    }

    @Override
    protected void registerButtons() {
        if (pending.isEmpty()) {
            reg(22, new StaticButton(MenuStack.of(Material.BARRIER,
                    MiniText.mm(Strings.text("menu.sandbox-review-menu.empty.title")),
                    new Lore().wrap(Strings.text("menu.sandbox-review-menu.empty.lore")))));
        } else {
            list.distribute(pending, this::reg);
        }
        reg(size.bottomCenter(), new MenuButton(
                () -> MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text("menu.sandbox-review-menu.close")), new Lore()),
                (p, c) -> p.closeInventory()));
    }

    private static ItemStack tile(PendingReview entry) {
        String owner = NameCache.nameNow(entry.owner());
        Lore lore = new Lore()
                .add(Strings.text("menu.sandbox-review-menu.tile.owner", "owner",
                        owner != null ? owner : Strings.text("menu.sandbox-review-menu.tile.owner-fallback")))
                .add(Strings.text("menu.sandbox-review-menu.tile.slot", "slot", entry.slot()))
                .add(Strings.text("menu.sandbox-review-menu.tile.waiting", "waited", waitedFor(entry.submittedAt())))
                .addEmpty()
                .add(Strings.text("menu.sandbox-review-menu.tile.click"));
        return MenuStack.of(entry.icon()).hideFlags()
                .name(MiniText.mm("<#fcca56>" + entry.name()))
                .lore(lore)
                .build();
    }

    static String waitedFor(long submittedAt) {
        if (submittedAt <= 0) {
            return Strings.text("menu.sandbox-review-menu.waited.unknown");
        }
        long minutes = Math.max(0, (System.currentTimeMillis() - submittedAt) / 60_000);
        if (minutes < 60) {
            return Strings.text(minutes == 1
                    ? "menu.sandbox-review-menu.waited.minutes.one" : "menu.sandbox-review-menu.waited.minutes.many",
                    "count", minutes);
        }
        long hours = minutes / 60;
        if (hours < 24) {
            return Strings.text(hours == 1
                    ? "menu.sandbox-review-menu.waited.hours.one" : "menu.sandbox-review-menu.waited.hours.many",
                    "count", hours);
        }
        long days = hours / 24;
        return Strings.text(days == 1
                ? "menu.sandbox-review-menu.waited.days.one" : "menu.sandbox-review-menu.waited.days.many",
                "count", days);
    }

    private void openEntry(Player player, PendingReview entry) {
        new SandboxReviewEntryMenu(houses, staff, entry, p -> openFor(p, houses, staff)).open(player);
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.custom("staff.review", staff::isMod);
    }
}
