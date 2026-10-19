package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.core.gui.ChestButton;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestMenuInv;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.skin.Skins;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.chat.ChatInput;
import com.mythicmc.sandboxmc.guestbook.GuestVisit;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.mail.Mailbox;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.permission.MemberRole;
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

import java.util.List;
import java.util.UUID;

public final class HouseMemberEditMenu extends ChestMenu {

    private static final int SLOT_SUBJECT = 13;
    private static final int SLOT_MESSAGE = 40;
    private static final int LADDER_ROW = 27;

    private final House house;
    private final Skins skins;
    private final Mailbox mail;
    private final UUID subject;
    private final HouseMembersMenu.Filter filter;
    private final int listPage;

    public HouseMemberEditMenu(House house, Skins skins, Mailbox mail, UUID subject,
                               HouseMembersMenu.Filter filter, int listPage) {
        super(Strings.text("menu.house-member-edit-menu.title"), ChestSize.SIX);
        this.house = house;
        this.skins = skins;
        this.mail = mail;
        this.subject = subject;
        this.filter = filter;
        this.listPage = listPage;
    }

    public void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        reg(SLOT_SUBJECT, new SubjectButton());

        List<MemberRole> ladder = MemberRole.ladder();
        int start = LADDER_ROW + (9 - ladder.size()) / 2;
        for (int i = 0; i < ladder.size(); i++) {
            MemberRole role = ladder.get(i);
            reg(start + i, new HouseTileButton(() -> roleTile(role), p -> assign(p, role)));
        }

        Lore messageLore = new Lore();
        Strings.lines("menu.house-member-edit-menu.message.lore", "name", NameCache.nameNow(subject))
                .forEach(messageLore::add);
        reg(SLOT_MESSAGE, new HouseTileButton(MenuStack.of(Material.WRITABLE_BOOK,
                MiniText.mm(Strings.text("menu.house-member-edit-menu.message.name")),
                messageLore),
                this::promptMessage));

        reg(size.bottomCenter() - 1, new HouseTileButton(
                MenuBar.back(Strings.text("menu.house-member-edit-menu.back-to-members")), this::backToList));
        reg(size.bottomCenter(), new HouseTileButton(MenuBar.close(), Player::closeInventory));

        // Remove only for actual members; a live-looking button that does nothing is worse than none.
        if (house.members().isMember(subject)) {
            Lore removeLore = new Lore();
            Strings.lines("menu.house-member-edit-menu.remove.lore", "name", NameCache.nameNow(subject))
                    .forEach(removeLore::add);
            reg(size.bottomCenter() + 1, new HouseTileButton(MenuStack.of(Material.TNT,
                    MiniText.mm("<" + Style.DESTRUCTIVE + ">"
                            + Strings.text("menu.house-member-edit-menu.remove.name")),
                    removeLore),
                    this::confirmRemove));
        }
    }

    private ItemStack roleTile(MemberRole role) {
        MemberRole current = house.members().role(subject);
        boolean active = role == current;

        Lore lore = new Lore().add("<gray>" + role.blurb()).addEmpty();
        for (Capability capability : Capability.grantableValues()) {
            lore.add(role.includes(capability)
                    ? "<green>✔ <gray>" + label(capability)
                    : "<dark_gray>✘ " + label(capability));
        }
        lore.addEmpty();
        if (active) {
            lore.add(Strings.text("menu.house-member-edit-menu.role-tile.assigned"));
        } else if (current == null) {
            lore.add(Strings.text("menu.house-member-edit-menu.role-tile.trust", "role", role.label()));
        } else if (role.rank() > current.rank()) {
            lore.add(Strings.text("menu.house-member-edit-menu.role-tile.promote", "role", role.label()));
        } else {
            lore.add(Strings.text("menu.house-member-edit-menu.role-tile.demote", "role", role.label()));
        }

        ItemBuilder2 builder = MenuStack.of(role.material()).hideFlags()
                .name(MiniText.mm("<" + role.color() + ">" + role.label())).lore(lore);
        if (active) {
            builder.glowing();
        }
        return builder.build();
    }

    private void assign(Player player, MemberRole role) {
        MemberRole current = house.members().role(subject);
        if (role == current) {
            Msg.cant(player, Strings.text("menu.house-member-edit-menu.assign.already-role",
                    "name", NameCache.nameNow(subject), "role", role.label()));
            return;
        }
        boolean joining = current == null;
        house.members().setRole(subject, role);
        house.members().save();
        if (joining) {
            AuditLog.record(house, player, AuditAction.MEMBER_ADDED, NameCache.nameNow(subject), null);
        }
        AuditLog.record(house, player, AuditAction.MEMBER_ROLE_SET, NameCache.nameNow(subject),
                role.name());
        Msg.changed(player, Msg.SUCCESS, "menu.house-member-edit-menu.feedback.subject",
                joining ? "menu.house-member-edit-menu.feedback.added" : "menu.house-member-edit-menu.feedback.role",
                "name", rankedName(subject), "role", role.label());
        reopen(player);
    }

    private void promptMessage(Player player) {
        String name = NameCache.nameNow(subject);
        ChatInput.open(player, Strings.text("menu.house-member-edit-menu.message.prompt", "name", name), text -> {
            if (text != null && !text.isBlank()) {
                mail.send(subject, player.getUsername(), text);
                Msg.success(player, Strings.text("menu.house-member-edit-menu.message.success", "name", name));
            }
            reopen(player);
        });
    }

    private void confirmRemove(Player player) {
        ItemStack question = new ItemBuilder(Material.TNT)
                .name(Style.DESTRUCTIVE + Strings.text("menu.house-member-edit-menu.remove.question-title",
                        "name", "&f" + NameCache.nameNow(subject) + "&f"))
                .lore(Strings.lines("menu.house-member-edit-menu.remove.question-lore"))
                .build();
        new ConfirmMenu(Strings.text("menu.house-member-edit-menu.remove.confirm-title"), question,
                p -> {
                    house.members().remove(subject);
                    house.members().save();
                    AuditLog.record(house, p, AuditAction.MEMBER_REMOVED, NameCache.nameNow(subject), null);
                    Msg.changed(p, Msg.WARN, "menu.house-member-edit-menu.feedback.subject",
                            "menu.house-member-edit-menu.feedback.removed", "name", rankedName(subject));
                    backToList(p);
                },
                this::reopen)
                .open(player);
    }

    /** The member's name in gray for a chat line. */
    private static String rankedName(UUID uuid) {
        return "<gray>" + MiniText.escape(NameCache.nameNow(uuid));
    }

    private void reopen(Player player) {
        new HouseMemberEditMenu(house, skins, mail, subject, filter, listPage).open(player);
    }

    private void backToList(Player player) {
        new HouseMembersMenu(house, skins, mail, filter, listPage).open(player);
    }

    private ItemStack subjectHead(Player viewer) {
        String name = NameCache.nameNow(subject);
        MemberRole role = house.members().role(subject);
        GuestVisit visit = house.guestbook().find(subject);
        boolean online = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(subject) != null;

        Lore lore = new Lore();
        lore.add(online ? Strings.text("menu.house-member-edit-menu.subject.online")
                : Strings.text("menu.house-member-edit-menu.subject.offline"));
        lore.add(Strings.text("menu.house-member-edit-menu.subject.last-seen", "value",
                HouseMembersMenu.lastSeen(online, visit == null ? 0L : visit.lastVisit())));
        lore.addEmpty();
        if (role == null) {
            lore.add(Strings.text("menu.house-member-edit-menu.subject.role-visitor"));
            lore.add(Strings.text("menu.house-member-edit-menu.subject.visitor-blurb"));
        } else {
            lore.add(Strings.text("menu.house-member-edit-menu.subject.role", "role",
                    "<" + role.color() + ">" + role.label()));
            lore.add(Strings.text("menu.house-member-edit-menu.subject.functions",
                    "count", role.capabilities().size(), "total", Capability.grantableValues().size()));
        }
        if (visit != null) {
            lore.addEmpty();
            lore.add(Strings.text("menu.house-member-edit-menu.subject.visits", "count", visit.visits()));
            lore.add(Strings.text("menu.house-member-edit-menu.subject.first-seen", "value",
                    TimeAgo.format(visit.firstVisit())));
        }
        lore.addEmpty();
        Strings.lines("menu.house-member-edit-menu.subject.hint").forEach(lore::add);

        String color = role == null ? "#E8C07D" : role.color();
        PlayerSkin skin = skins.cached(name);
        if (skin == null) {
            resolveSubjectSkin(viewer, name);
            return MenuStack.of(Material.PLAYER_HEAD, MiniText.mm("<" + color + ">" + name), lore);
        }
        return MenuStack.ofHead(new ResolvableProfile(skin)).hideFlags()
                .name(MiniText.mm("<" + color + ">" + name)).lore(lore).build();
    }

    private void resolveSubjectSkin(Player viewer, String name) {
        skins.resolve(name, skin -> {
            if (skin == null) {
                return;
            }
            // Only re-render if this editor is still the open menu.
            MinecraftServer.getSchedulerManager().scheduleNextTick(() -> {
                if (ChestMenuInv.getOpenMenu(viewer) == this) {
                    ChestMenuInv.rerender(viewer);
                }
            });
        });
    }

    private static String label(Capability capability) {
        return switch (capability) {
            case BUILD -> Strings.text("menu.house-member-edit-menu.capability.build");
            case WORLDEDIT -> Strings.text("menu.house-member-edit-menu.capability.worldedit");
            case CHANGE_GAMEMODE -> Strings.text("menu.house-member-edit-menu.capability.change-gamemode");
            case OPEN_MENU -> Strings.text("menu.house-member-edit-menu.capability.open-menu");
            case FLIGHT -> Strings.text("menu.house-member-edit-menu.capability.flight");
            case CONTAINERS -> Strings.text("menu.house-member-edit-menu.capability.containers");
            case NPCS -> Strings.text("menu.house-member-edit-menu.capability.npcs");
            case DECOR -> Strings.text("menu.house-member-edit-menu.capability.decor");
            case SCRIPTING -> Strings.text("menu.house-member-edit-menu.capability.scripting");
            case WORLD_SETTINGS -> Strings.text("menu.house-member-edit-menu.capability.world-settings");
            default -> capability.name().toLowerCase();
        };
    }

    private final class SubjectButton implements ChestButton {
        @Override
        public ItemStack renderButton(Player player) {
            return subjectHead(player);
        }
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.OPEN_MENU);
    }
}
