package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.chat.ChatInput;
import com.mythicmc.sandboxmc.engine.editor.MenuButton;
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

    private static final int SLOT_VISIT = 11;
    private static final int SLOT_APPROVE = 13;
    private static final int SLOT_DENY = 15;
    private static final int SLOT_PICK = 22;

    private final HouseManager houses;
    private final Staff staff;
    private final PendingReview entry;
    private final Consumer<Player> back;

    public SandboxReviewEntryMenu(HouseManager houses, Staff staff, PendingReview entry, Consumer<Player> back) {
        super(Strings.text("menu.sandbox-review-entry-menu.title", "name", entry.name()), ChestSize.FOUR);
        this.houses = houses;
        this.staff = staff;
        this.entry = entry;
        this.back = back;
    }

    public void open(Player player) {
        display(player);
    }

    private HouseSettings settings() {
        return houses.settingsOf(entry.owner(), entry.slot());
    }

    private String ownerName() {
        String name = NameCache.nameNow(entry.owner());
        return name != null ? name : Strings.text("menu.sandbox-review-entry-menu.owner-fallback");
    }

    @Override
    protected void registerButtons() {
        reg(SLOT_VISIT, new MenuButton(this::renderVisit, (p, c) -> visit(p)));
        reg(SLOT_APPROVE, new MenuButton(this::renderApprove, (p, c) -> approve(p)));
        reg(SLOT_DENY, new MenuButton(this::renderDeny, (p, c) -> promptDeny(p)));
        reg(SLOT_PICK, new MenuButton(this::renderPick, (p, c) -> togglePick(p)));

        reg(size.bottomCenter() - 1, new MenuButton(
                () -> MenuStack.of(Material.ARROW, MiniText.mm(Strings.text("menu.sandbox-review-entry-menu.footer.back-name")), new Lore()),
                (p, c) -> back.accept(p)));
        reg(size.bottomCenter(), new MenuButton(
                () -> MenuStack.of(Material.BARRIER, MiniText.mm(Strings.text("menu.sandbox-review-entry-menu.footer.close-name")), new Lore()),
                (p, c) -> p.closeInventory()));
    }

    private ItemStack renderVisit() {
        HouseSettings settings = settings();
        Lore lore = new Lore()
                .add(Strings.text("menu.sandbox-review-entry-menu.visit.by", "owner", ownerName()))
                .add(Strings.text("menu.sandbox-review-entry-menu.visit.slot", "slot", entry.slot()))
                .add(Strings.text("menu.sandbox-review-entry-menu.visit.waiting",
                        "waited", SandboxReviewMenu.waitedFor(entry.submittedAt())));
        if (settings != null) {
            lore.add(Strings.text("menu.sandbox-review-entry-menu.visit.claim",
                    "color", settings.category().color(),
                    "symbol", settings.category().symbol(),
                    "display", settings.category().display()));
        }
        lore.addEmpty()
                .wrap(Strings.text("menu.sandbox-review-entry-menu.visit.description"))
                .addEmpty()
                .add(Strings.text("menu.sandbox-review-entry-menu.visit.cta"));
        return MenuStack.of(Material.ENDER_PEARL, MiniText.mm(Strings.text("menu.sandbox-review-entry-menu.visit.name")), lore);
    }

    private ItemStack renderApprove() {
        Lore lore = new Lore();
        lore.wrap(Strings.text("menu.sandbox-review-entry-menu.approve.description"));
        lore.addEmpty();
        lore.add(Strings.text("menu.sandbox-review-entry-menu.approve.cta"));
        return MenuStack.of(Material.LIME_DYE, MiniText.mm(Strings.text("menu.sandbox-review-entry-menu.approve.name")), lore);
    }

    private ItemStack renderDeny() {
        Lore lore = new Lore();
        lore.wrap(Strings.text("menu.sandbox-review-entry-menu.deny.description"));
        lore.addEmpty();
        lore.add(Strings.text("menu.sandbox-review-entry-menu.deny.reason-hint"));
        lore.addEmpty();
        lore.add(Strings.text("menu.sandbox-review-entry-menu.deny.cta"));
        return MenuStack.of(Material.RED_DYE, MiniText.mm(Strings.text("menu.sandbox-review-entry-menu.deny.name")), lore);
    }

    private ItemStack renderPick() {
        HouseSettings settings = settings();
        boolean picked = settings != null && settings.staffPick();
        boolean published = settings != null && settings.publish().isPublic();
        Lore lore = new Lore();
        lore.wrap(Strings.text("menu.sandbox-review-entry-menu.pick.description"));
        lore.addEmpty();
        if (!published) {
            // Picking something nobody can visit would put a dead tile in the row.
            lore.add(Strings.text("menu.sandbox-review-entry-menu.pick.approve-first"));
        } else if (picked) {
            lore.add(Strings.text("menu.sandbox-review-entry-menu.pick.currently-picked"));
            lore.addEmpty();
            lore.add(Strings.text("menu.sandbox-review-entry-menu.pick.unpick-cta"));
        } else {
            lore.add(Strings.text("menu.sandbox-review-entry-menu.pick.pick-cta"));
        }
        return MenuStack.of(Material.AMETHYST_SHARD, MiniText.mm(Strings.text("menu.sandbox-review-entry-menu.pick.name")), lore);
    }

    private void visit(Player player) {
        HouseVisits.prepare(player, houses, entry.owner(), entry.slot(), house -> {
            if (!staff.isMod(player)) return;
            player.closeInventory();
            Worlds.send(player, house.instance(), house.visitorSpawn());
            Msg.teleport(player, Strings.text("menu.sandbox-review-entry-menu.visit-message", "owner", ownerName()));
        });
    }

    private void approve(Player player) {
        if (!houses.review(entry.owner(), entry.slot(), PublishState.PUBLISHED, "")) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("menu.sandbox-review-entry-menu.gone"));
            back.accept(player);
            return;
        }
        AuditLog.record(entry.owner(), entry.slot(), player.getUuid(), player.getUsername(),
                AuditAction.PUBLISH_REVIEWED, Strings.text("menu.sandbox-review-entry-menu.approve.audit-target"),
                null, null, null, true);
        Sounds.success(player);
        Msg.success(player, Strings.text("menu.sandbox-review-entry-menu.approve.success", "owner", ownerName()));
        tellOwner(entry.owner(), "PUBLISHED",
                Strings.text("menu.sandbox-review-entry-menu.approve.notify"), true);
        // Stay on this sandbox rather than bouncing out, so a pick straight after an approve is one click.
        reopen(player);
    }

    private void promptDeny(Player player) {
        ChatInput.open(player, Strings.text("menu.sandbox-review-entry-menu.deny.prompt"), text -> {
            if (text == null || text.isBlank()) {
                Sounds.fail(player);
                Msg.cant(player, Strings.text("menu.sandbox-review-entry-menu.deny.needs-reason"));
                reopen(player);
                return;
            }
            String reason = text.trim();
            if (!houses.review(entry.owner(), entry.slot(), PublishState.REJECTED, reason)) {
                Sounds.fail(player);
                Msg.cant(player, Strings.text("menu.sandbox-review-entry-menu.gone"));
                back.accept(player);
                return;
            }
            AuditLog.record(entry.owner(), entry.slot(), player.getUuid(), player.getUsername(),
                    AuditAction.PUBLISH_REVIEWED, Strings.text("menu.sandbox-review-entry-menu.deny.audit-target"),
                    reason, null, null, true);
            Sounds.success(player);
            Msg.success(player, Strings.text("menu.sandbox-review-entry-menu.deny.success", "owner", ownerName()));
            tellOwner(entry.owner(), "NOT PUBLISHED",
                    Strings.text("menu.sandbox-review-entry-menu.deny.notify", "reason", reason), false);
            back.accept(player);
        });
    }

    private void togglePick(Player player) {
        HouseSettings settings = settings();
        if (settings == null || !settings.publish().isPublic()) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("menu.sandbox-review-entry-menu.pick.approve-first-cant"));
            return;
        }
        Boolean now = houses.toggleStaffPick(entry.owner(), entry.slot());
        if (now == null) {
            Sounds.fail(player);
            Msg.cant(player, Strings.text("menu.sandbox-review-entry-menu.gone"));
            back.accept(player);
            return;
        }
        AuditLog.record(entry.owner(), entry.slot(), player.getUuid(), player.getUsername(),
                AuditAction.PUBLISH_REVIEWED, now ? Strings.text("menu.sandbox-review-entry-menu.pick.audit-picked")
                        : Strings.text("menu.sandbox-review-entry-menu.pick.audit-unpicked"),
                null, null, null, true);
        Sounds.success(player);
        if (now) {
            tellOwner(entry.owner(), "STAFF PICK",
                    Strings.text("menu.sandbox-review-entry-menu.pick.notify"), true);
        }
        reopen(player);
    }

    private static void tellOwner(UUID owner, String subject, String detail, boolean good) {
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
