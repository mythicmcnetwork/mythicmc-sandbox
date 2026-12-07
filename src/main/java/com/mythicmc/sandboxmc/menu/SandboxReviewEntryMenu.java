package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.chat.ChatInput;
import com.mythicmc.sandboxmc.house.HouseVisits;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.house.HouseSettings;
import com.mythicmc.sandboxmc.house.PendingReview;
import com.mythicmc.sandboxmc.house.PublishState;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.rank.Staff;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.util.NameCache;
import com.mythicmc.sandboxmc.util.Worlds;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.UUID;
import java.util.function.Consumer;

public final class SandboxReviewEntryMenu extends ChestMenu {

    private final HouseManager houses;
    private final Staff staff;
    private final PendingReview entry;
    private final Consumer<Player> back;

    public SandboxReviewEntryMenu(HouseManager houses, Staff staff, PendingReview entry, Consumer<Player> back) {
        super(t("title", "name", entry.name()), ChestSize.FOUR);
        this.houses = houses;
        this.staff = staff;
        this.entry = entry;
        this.back = back;
    }

    public void open(Player player) {
        display(player);
    }

    private static String t(String key, Object... fills) {
        return Strings.text("menu.sandbox-review-entry-menu." + key, fills);
    }

    private HouseSettings settings() {
        return houses.settingsOf(entry.owner(), entry.slot());
    }

    private String ownerName() {
        String name = NameCache.nameNow(entry.owner());
        return name != null ? name : t("owner-fallback");
    }

    @Override
    protected void registerButtons() {
        reg(11, TileButton.any(this::renderVisit, this::visit));
        reg(13, TileButton.any(() -> MenuBar.tile(Material.LIME_DYE, t("approve.name"),
                MenuBar.wrapped(t("approve.description"), "", t("approve.cta"))), this::approve));
        reg(15, TileButton.any(() -> MenuBar.tile(Material.RED_DYE, t("deny.name"),
                MenuBar.wrapped(t("deny.description"), "", t("deny.reason-hint"), "", t("deny.cta"))), this::promptDeny));
        reg(22, TileButton.any(this::renderPick, this::togglePick));
        reg(size.bottomCenter() - 1, TileButton.any(MenuBar.arrow(t("footer.back-name")), back));
        reg(size.bottomCenter(), TileButton.any(MenuBar.tile(Material.BARRIER, t("footer.close-name"), new Lore()),
                Player::closeInventory));
    }

    private ItemStack renderVisit() {
        HouseSettings settings = settings();
        Lore lore = MenuBar.lines(t("visit.by", "owner", ownerName()), t("visit.slot", "slot", entry.slot()),
                t("visit.waiting", "waited", SandboxReviewMenu.waitedFor(entry.submittedAt())));
        if (settings != null) {
            lore.add(t("visit.claim", "color", settings.category().color(), "symbol", settings.category().symbol(),
                    "display", settings.category().display()));
        }
        lore.addEmpty().wrap(t("visit.description")).addEmpty().add(t("visit.cta"));
        return MenuBar.tile(Material.ENDER_PEARL, t("visit.name"), lore);
    }

    private ItemStack renderPick() {
        HouseSettings settings = settings();
        Lore lore = MenuBar.wrapped(t("pick.description"), "");
        if (settings == null || !settings.publish().isPublic()) {
            // Picking something nobody can visit would put a dead tile in the row.
            lore.add(t("pick.approve-first"));
        } else if (settings.staffPick()) {
            lore.add(MenuBar.lines(t("pick.currently-picked"), "", t("pick.unpick-cta")));
        } else {
            lore.add(t("pick.pick-cta"));
        }
        return MenuBar.tile(Material.AMETHYST_SHARD, t("pick.name"), lore);
    }

    private void visit(Player player) {
        HouseVisits.prepare(player, houses, entry.owner(), entry.slot(), house -> {
            if (!staff.isMod(player)) return;
            player.closeInventory();
            Worlds.send(player, house.instance(), house.visitorSpawn());
            Msg.teleport(player, t("visit-message", "owner", ownerName()));
        });
    }

    private void approve(Player player) {
        if (!houses.review(entry.owner(), entry.slot(), PublishState.PUBLISHED, "")) {
            Sounds.fail(player);
            Msg.cant(player, t("gone"));
            back.accept(player);
            return;
        }
        AuditLog.record(entry.owner(), entry.slot(), player.getUuid(), player.getUsername(),
                AuditAction.PUBLISH_REVIEWED, t("approve.audit-target"),
                null, null, null, true);
        Sounds.success(player);
        Msg.success(player, t("approve.success", "owner", ownerName()));
        tellOwner(entry.owner(), t("approve.notify"), true);
        // Stay on this sandbox rather than bouncing out, so a pick straight after an approve is one click.
        reopen(player);
    }

    private void promptDeny(Player player) {
        ChatInput.open(player, t("deny.prompt"), text -> {
            if (text == null || text.isBlank()) {
                Sounds.fail(player);
                Msg.cant(player, t("deny.needs-reason"));
                reopen(player);
                return;
            }
            String reason = text.trim();
            if (!houses.review(entry.owner(), entry.slot(), PublishState.REJECTED, reason)) {
                Sounds.fail(player);
                Msg.cant(player, t("gone"));
                back.accept(player);
                return;
            }
            AuditLog.record(entry.owner(), entry.slot(), player.getUuid(), player.getUsername(),
                    AuditAction.PUBLISH_REVIEWED, t("deny.audit-target"),
                    reason, null, null, true);
            Sounds.success(player);
            Msg.success(player, t("deny.success", "owner", ownerName()));
            tellOwner(entry.owner(), t("deny.notify", "reason", reason), false);
            back.accept(player);
        });
    }

    private void togglePick(Player player) {
        HouseSettings settings = settings();
        if (settings == null || !settings.publish().isPublic()) {
            Sounds.fail(player);
            Msg.cant(player, t("pick.approve-first-cant"));
            return;
        }
        Boolean now = houses.toggleStaffPick(entry.owner(), entry.slot());
        if (now == null) {
            Sounds.fail(player);
            Msg.cant(player, t("gone"));
            back.accept(player);
            return;
        }
        AuditLog.record(entry.owner(), entry.slot(), player.getUuid(), player.getUsername(),
                AuditAction.PUBLISH_REVIEWED, t(now ? "pick.audit-picked" : "pick.audit-unpicked"),
                null, null, null, true);
        Sounds.success(player);
        if (now) {
            tellOwner(entry.owner(), t("pick.notify"), true);
        }
        reopen(player);
    }

    private static void tellOwner(UUID owner, String detail, boolean good) {
        Player online = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(owner);
        if (online == null) {
            return;
        }
        if (good) {
            Msg.success(online, detail);
        } else {
            Msg.fail(online, detail);
        }
    }

    private void reopen(Player player) {
        reload().display(player);
    }

    @Override
    protected MenuGate gate() {
        return MenuGate.custom("staff.review", staff::isMod);
    }
}
