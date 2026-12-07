package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.chat.ChatInput;
import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.permission.MemberRole;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.util.NameCache;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.UUID;

public final class HouseMemberEditMenu extends ChestMenu {

    private static final int SLOT_SUBJECT = 13;
    private static final int SLOT_MESSAGE = 40;
    private static final int LADDER_ROW = 27;

    private final House house;
    private final UUID subject;
    private final MembersEditor.Filter filter;
    private final int listPage;

    HouseMemberEditMenu(House house, UUID subject, MembersEditor.Filter filter, int listPage) {
        super(Strings.text("menu.house-member-edit-menu.title"), ChestSize.SIX);
        this.house = house;
        this.subject = subject;
        this.filter = filter;
        this.listPage = listPage;
    }

    public void open(Player player) {
        display(player);
    }

    @Override
    protected void registerButtons() {
        reg(SLOT_SUBJECT, new TileButton(this::subjectHead, (p, c) -> {
        }));

        List<MemberRole> ladder = MemberRole.ladder();
        int start = LADDER_ROW + (9 - ladder.size()) / 2;
        for (int i = 0; i < ladder.size(); i++) {
            MemberRole role = ladder.get(i);
            reg(start + i, TileButton.any(() -> roleTile(role), p -> assign(p, role)));
        }

        String name = NameCache.nameNow(subject);
        reg(SLOT_MESSAGE, TileButton.any(MenuBar.tile(Material.WRITABLE_BOOK,
                Strings.text("menu.house-member-edit-menu.message.name"),
                MenuBar.lines(Strings.lines("menu.house-member-edit-menu.message.lore", "name", name).toArray(String[]::new))),
                this::promptMessage));
        reg(size.bottomCenter() - 1, TileButton.any(
                MenuBar.back(Strings.text("menu.house-member-edit-menu.back-to-members")), this::backToList));
        reg(size.bottomCenter(), TileButton.any(MenuBar.close(), Player::closeInventory));

        // Remove only for actual members; a live-looking button that does nothing is worse than none.
        if (house.members().isMember(subject)) {
            reg(size.bottomCenter() + 1, TileButton.any(MenuBar.tile(Material.TNT,
                    "<" + Style.DESTRUCTIVE + ">" + Strings.text("menu.house-member-edit-menu.remove.name"),
                    MenuBar.lines(Strings.lines("menu.house-member-edit-menu.remove.lore", "name", name).toArray(String[]::new))),
                    this::confirmRemove));
        }
    }

    private ItemStack subjectHead(Player viewer) {
        MemberRole role = house.members().role(subject);
        Lore lore = MembersEditor.profile("menu.house-member-edit-menu.subject", subject, role, house.guestbook().find(subject))
                .addEmpty();
        Strings.lines("menu.house-member-edit-menu.subject.hint").forEach(lore::add);
        return MembersEditor.head(this, viewer, NameCache.nameNow(subject), role, lore);
    }

    private ItemStack roleTile(MemberRole role) {
        MemberRole current = house.members().role(subject);
        Lore lore = new Lore().add("<gray>" + role.blurb()).addEmpty();
        for (Capability capability : Capability.grantableValues()) {
            String label = Strings.text("menu.house-member-edit-menu.capability."
                    + capability.name().toLowerCase().replace('_', '-'));
            lore.add(role.includes(capability) ? "<green>✔ <gray>" + label : "<dark_gray>✘ " + label);
        }
        String action = role == current ? "assigned"
                : current == null ? "trust"
                : role.rank() > current.rank() ? "promote" : "demote";
        lore.addEmpty().add(Strings.text("menu.house-member-edit-menu.role-tile." + action, "role", role.label()));
        return MenuBar.tile(role.material(), "<" + role.color() + ">" + role.label(), lore, role == current);
    }

    private void assign(Player player, MemberRole role) {
        MemberRole current = house.members().role(subject);
        String name = NameCache.nameNow(subject);
        if (role == current) {
            Msg.cant(player, Strings.text("menu.house-member-edit-menu.assign.already-role", "name", name, "role", role.label()));
            return;
        }
        house.members().setRole(subject, role);
        house.members().save();
        if (current == null) {
            AuditLog.record(house, player, AuditAction.MEMBER_ADDED, name, null);
        }
        AuditLog.record(house, player, AuditAction.MEMBER_ROLE_SET, name, role.name());
        Msg.changed(player, Msg.SUCCESS, "menu.house-member-edit-menu.feedback.subject",
                current == null ? "menu.house-member-edit-menu.feedback.added" : "menu.house-member-edit-menu.feedback.role",
                "name", grayName(), "role", role.label());
        reopen(player);
    }

    private void promptMessage(Player player) {
        String name = NameCache.nameNow(subject);
        ChatInput.open(player, Strings.text("menu.house-member-edit-menu.message.prompt", "name", name), text -> {
            if (text != null && !text.isBlank()) {
                MembersEditor.mail().send(subject, player.getUsername(), text);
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
        new ConfirmMenu(Strings.text("menu.house-member-edit-menu.remove.confirm-title"), question, p -> {
            house.members().remove(subject);
            house.members().save();
            AuditLog.record(house, p, AuditAction.MEMBER_REMOVED, NameCache.nameNow(subject), null);
            Msg.changed(p, Msg.WARN, "menu.house-member-edit-menu.feedback.subject",
                    "menu.house-member-edit-menu.feedback.removed", "name", grayName());
            backToList(p);
        }, this::reopen).open(player);
    }

    /** The member's name in gray for a chat line. */
    private String grayName() {
        return "<gray>" + MiniText.escape(NameCache.nameNow(subject));
    }

    private void reopen(Player player) {
        new HouseMemberEditMenu(house, subject, filter, listPage).open(player);
    }

    private void backToList(Player player) {
        new MembersEditor(house, filter, listPage).show(player);
    }

    @Override
    protected MenuGate gate() {
        return Gates.of(Capability.OPEN_MENU);
    }
}
