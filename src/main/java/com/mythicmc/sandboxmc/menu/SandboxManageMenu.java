package com.mythicmc.sandboxmc.menu;

import com.mythicmc.sandboxmc.core.gui.ChestMenu;
import com.mythicmc.sandboxmc.core.gui.ChestSize;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.core.gui.builtin.StaticButton;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.core.gui.util.MenuStack;
import com.mythicmc.sandboxmc.core.text.Text;
import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.build.support.BlockFmt;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.chat.ChatInput;
import com.mythicmc.sandboxmc.engine.editor.PickerMenu;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.house.HouseSettings;
import com.mythicmc.sandboxmc.house.HouseVisits;
import com.mythicmc.sandboxmc.house.PublishState;
import com.mythicmc.sandboxmc.house.SandboxCategory;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.util.Worlds;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.minestom.server.MinecraftServer;
import net.minestom.server.entity.Player;
import net.minestom.server.item.Material;
import net.minestom.server.timer.TaskSchedule;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Settings resolve through {@link HouseManager#settingsOf} on every read and write, never held in a field, so a sandbox
 * someone just walked into cannot get a stale copy saved over it.
 */
public final class SandboxManageMenu extends ChestMenu {

    private static final long EVACUATE_MILLIS = 10_000;

    /**
     * Not {@code Capability.OPEN_MENU}: that asks about the sandbox you stand in, and this menu is about the ones you
     * own. The ownership check in {@link #open} is the protection.
     */
    static final MenuGate OWN_SANDBOXES =
            MenuGate.open("your own sandboxes only, checked by owner uuid in open()");

    /** Shared with {@link HouseIconMenu} and {@link MySandboxesMenu}: every sandbox chat record wears this subject. */
    static final String FEEDBACK_SUBJECT = "menu.sandbox-manage-menu.feedback.subject";

    private final UUID owner;
    private final int slot;

    public SandboxManageMenu(UUID owner, int slot) {
        super(t("title"), ChestSize.FOUR);
        this.owner = owner;
        this.slot = slot;
    }

    public static void openFor(Player player, int slot) {
        new SandboxManageMenu(player.getUuid(), slot).open(player);
    }

    /** Every path in goes through here, so the ownership check lives here: this menu edits by uuid. */
    public void open(Player player) {
        if (!player.getUuid().equals(owner)) {
            Sounds.fail(player);
            Msg.cant(player, t("not-owner"));
            return;
        }
        display(player);
    }

    @Override
    protected void registerButtons() {
        HouseSettings settings = settings();
        String slotLabel = t("slot-label", "slot", slot);
        if (settings == null) {
            reg(size.middleCenter(), new StaticButton(MenuBar.tile(Material.BARRIER, t("gone.name"),
                    MenuBar.lines(t("gone.description"), "", slotLabel))));
        } else {
            SandboxCategory category = settings.category();
            // Top centre: which sandbox this is, so people do not rename the wrong plot.
            reg(4, new StaticButton(MenuStack.of(settings.icon()).hideFlags()
                    .name(Text.color("#A9E8FF" + settings.name()))
                    .lore(MenuBar.lines(slotLabel, "", t("header.managing")))
                    .build()));
            reg(10, TileButton.any(MenuBar.tile(Material.NAME_TAG, t("rename.name"),
                    MenuBar.lines(t("rename.description-line1"), t("rename.description-line2"), "")
                            .add(Text.color(t("rename.current", "name", settings.name())))
                            .addEmpty().add(t("rename.cta"))), this::promptRename));
            reg(12, TileButton.any(MenuBar.tile(settings.icon(), t("icon.name"),
                    MenuBar.lines(t("icon.description-line1"), t("icon.description-line2"), "",
                            t("icon.current", "name", BlockFmt.getName(settings.icon())), "", t("click-to-choose"))),
                    p -> new HouseIconMenu(owner, slot, 0, "").open(p)));
            reg(14, TileButton.any(MenuBar.tile(category.icon(), t("category.name", "color", category.color()),
                    MenuBar.lines(t("category.description-line1"), t("category.description-line2"), "",
                            t("category.current", "color", category.color(), "symbol", category.symbol(),
                                    "display", category.display()), "", t("click-to-choose"))),
                    this::chooseCategory));
            reg(16, TileButton.any(MenuBar.tile(publishIcon(settings.publish()),
                    t("publish.name", "color", publishColor(settings.publish())), publishLore(settings)),
                    this::submitForReview));
        }
        reg(size.bottomCenter() - 1, TileButton.any(MenuBar.arrow(t("footer.back-name")), MySandboxesMenu::openFor));
        reg(size.bottomCenter(), TileButton.any(MenuBar.close(), Player::closeInventory));
        // The staff archive is a safety net, not an offer to the player: tell them the delete is final.
        reg(size.bottomCenter() + 1, TileButton.any(MenuBar.tile(Material.TNT, t("footer.delete-name"),
                MenuBar.lines(t("footer.delete-description-line1"), t("footer.delete-description-line2"), "",
                        t("cannot-be-undone"), "", t("footer.delete-cta"))), this::confirmDelete));
    }

    private static String t(String key, Object... fills) {
        return Strings.text("menu.sandbox-manage-menu." + key, fills);
    }

    private HouseSettings settings() {
        return SandboxServices.houses().settingsOf(owner, slot);
    }

    private void promptRename(Player player) {
        HouseSettings settings = settings();
        if (settings == null) {
            reopen(player);
            return;
        }
        // Chat input, not a sign: echoes the current name, no client cap, colours free.
        ChatInput.open(player, t("rename.prompt",
                "max", HouseSettings.MAX_NAME_LENGTH), settings.name(), text -> {
            // null = they typed "cancel"; reopen unchanged.
            if (text != null) {
                HouseSettings live = settings();
                if (live == null) {
                    reopen(player);
                    return;
                }
                if (Text.visibleLength(text) > HouseSettings.MAX_NAME_LENGTH) {
                    Msg.cant(player, t("rename.too-long",
                            "max", HouseSettings.MAX_NAME_LENGTH));
                } else {
                    String was = live.name();
                    live.setName(text);
                    live.save();
                    audit(player, AuditAction.SETTING_RENAME, text,
                            t("rename.audit-was", "was", was));
                    SandboxServices.houses().invalidateBrowseCache();
                    Msg.changed(player, Msg.SUCCESS, FEEDBACK_SUBJECT, "menu.sandbox-manage-menu.feedback.renamed",
                            "slot", slot, "name", chatName(text));
                }
            }
            reopen(player);
        });
    }

    /** A sandbox name for a chat line: the &-colour codes a player types resolved away, then tags escaped. */
    static String chatName(String name) {
        return MiniText.escape(PlainTextComponentSerializer.plainText().serialize(Text.color(name)));
    }

    private void submitForReview(Player player) {
        HouseSettings settings = settings();
        if (settings == null) {
            reopen(player);
            return;
        }
        PublishState state = settings.publish();
        if (!state.canSubmit()) {
            Msg.cant(player, t("submit.already-pending"));
            return;
        }
        if (state == PublishState.PUBLISHED) {
            Msg.cant(player, t("submit.already-public"));
            return;
        }
        settings.setPublish(PublishState.PENDING);
        // Clear the old denial note so it does not read as the new submission being turned down.
        settings.setReviewNote("");
        settings.setSubmittedAt(System.currentTimeMillis());
        settings.save();
        audit(player, AuditAction.SETTING_PUBLISH, t("submit.audit-target"),
                t("submit.audit-detail"));
        Msg.changed(player, Msg.SUCCESS, FEEDBACK_SUBJECT, "menu.sandbox-manage-menu.feedback.submitted",
                "slot", slot, "name", chatName(settings.name()));
        reopen(player);
    }

    private void chooseCategory(Player player) {
        HouseSettings settings = settings();
        if (settings == null) {
            reopen(player);
            return;
        }
        new PickerMenu<SandboxCategory>(
                t("category-picker.title"),
                Arrays.asList(SandboxCategory.values()), 0,
                category -> "<" + category.color() + ">" + category.symbol() + " " + category.display(),
                SandboxCategory::icon,
                t("category-picker.action"),
                t("category-picker.back"),
                (picker, category) -> {
                    HouseSettings live = settings();
                    if (live != null) {
                        live.setCategory(category);
                        live.save();
                        audit(picker, AuditAction.SETTING_CATEGORY, category.display(),
                                t("category-picker.audit-detail"));
                        // A category change moves the sandbox between browser rows, so drop the cached scan.
                        SandboxServices.houses().invalidateBrowseCache();
                        Msg.changed(picker, Msg.SUCCESS, FEEDBACK_SUBJECT, "menu.sandbox-manage-menu.feedback.category",
                                "slot", slot, "category", MiniText.escape(category.display()));
                    }
                    reopen(picker);
                },
                this::reopen)
                .withDescription(SandboxCategory::blurb)
                .withGate(OWN_SANDBOXES)
                .open(player);
    }

    /**
     * Refuses while the owner stands in it: deleting the world under them evacuates them off this server, since a
     * sandbox is the only place a player is spawned.
     */
    private void confirmDelete(Player player) {
        HouseSettings settings = settings();
        if (settings == null) {
            reopen(player);
            return;
        }
        House standingIn = SandboxServices.houses().byInstance(player.getInstance());
        if (standingIn != null && standingIn.owner().equals(owner) && standingIn.slot() == slot) {
            Sounds.fail(player);
            Msg.cant(player, t("delete.standing-in"));
            return;
        }
        Sounds.click(player);
        // Slot number in the name, not the sandbox's own: its owner colours would repaint the rest of the line.
        new ConfirmMenu(t("delete.menu-title"), settings.icon(),
                t("delete.confirm-name", "slot", slot),
                new Lore()
                        .add(Text.color(t("delete.confirm-deleting",
                                "name", settings.name())))
                        .addEmpty()
                        .add(t("cannot-be-undone"))
                        .add(t("delete.confirm-line1"))
                        .add(t("delete.confirm-line2"))
                        .add(t("delete.confirm-line3"))
                        .addEmpty()
                        .add(t("delete.confirm-line4")),
                this::doDelete, this::reopen)
                .withGate(OWN_SANDBOXES)
                .open(player);
    }

    private void doDelete(Player player) {
        HouseManager houses = SandboxServices.houses();
        HouseSettings settings = settings();
        if (settings == null) {
            reopen(player);
            return;
        }
        String name = settings.name();
        // Logged before the delete: afterwards the sandbox has no name left to write.
        audit(player, AuditAction.SANDBOX_DELETED, name,
                t("delete.audit-detail", "slot", slot));
        player.closeInventory();
        // Appended as a component, never concatenated into the MiniMessage string: a player-authored name could contain
        // <click:...>. Text.color resolves legacy &-codes only.
        player.sendMessage(Msg.plain(Msg.INFO, t("delete.deleting-prefix"))
                .append(Text.color(name))
                .append(MiniText.mm(t("delete.deleting-suffix"))));
        Runnable delete = () -> houses.delete(owner, slot, ok -> {
            if (!player.isOnline()) {
                return;
            }
            if (!ok) {
                Sounds.fail(player);
                Msg.fail(player, t("delete.failed"));
                return;
            }
            // Otherwise next login spawns them into the deleted slot, quietly creating a blank sandbox.
            repointHome(houses);
            Sounds.success(player);
            Msg.changed(player, Msg.WARN, FEEDBACK_SUBJECT, "menu.sandbox-manage-menu.feedback.deleted",
                    "slot", slot, "name", chatName(name));
            MySandboxesMenu.openFor(player);
        });
        House live = houses.loadedHouse(owner, slot);
        if (live == null) {
            delete.run();
        } else {
            sendEveryoneHome(houses, live, delete);
        }
    }

    /**
     * Sends everyone inside to their own sandbox before the delete unloads this one, which would otherwise disconnect
     * them. Waits until they have left, at most {@link #EVACUATE_MILLIS}; anyone with nowhere else to go is still
     * disconnected by the unload.
     */
    private void sendEveryoneHome(HouseManager houses, House live, Runnable then) {
        List<Player> routed = new ArrayList<>();
        for (Player inside : List.copyOf(live.instance().getPlayers())) {
            int home = homeSlotAfterDelete(houses, inside.getUuid());
            if (home < 1) {
                continue;
            }
            routed.add(inside);
            HouseVisits.prepare(inside, houses, inside.getUuid(), home,
                    house -> Worlds.send(inside, house.instance(), house.arrival(inside, house.worldSpawn())));
        }
        long deadline = System.currentTimeMillis() + EVACUATE_MILLIS;
        MinecraftServer.getSchedulerManager().submitTask(() -> {
            boolean waiting = routed.stream().anyMatch(p -> p.isOnline() && p.getInstance() == live.instance());
            if (waiting && System.currentTimeMillis() < deadline) {
                return TaskSchedule.tick(1);
            }
            then.run();
            return TaskSchedule.stop();
        });
    }

    /** The slot a player goes home to once this one is gone, or -1 when the owner has no other sandbox. */
    private int homeSlotAfterDelete(HouseManager houses, UUID player) {
        var lastHouses = SandboxServices.lastHouses();
        int home = lastHouses == null ? 1 : lastHouses.slotFor(player);
        if (!player.equals(owner) || home != slot) {
            return home;
        }
        return houses.listHouses(owner).stream()
                .mapToInt(summary -> summary.slot())
                .filter(other -> other != slot)
                .findFirst()
                .orElse(-1);
    }

    private void repointHome(HouseManager houses) {
        var lastHouses = SandboxServices.lastHouses();
        if (lastHouses == null || lastHouses.slotFor(owner) != slot) {
            return;
        }
        houses.listHouses(owner).stream().findFirst()
                .ifPresent(remaining -> lastHouses.set(owner, remaining.slot()));
    }

    private void reopen(Player player) {
        new SandboxManageMenu(owner, slot).open(player);
    }

    private void audit(Player actor, AuditAction action, String target, String detail) {
        AuditLog.record(owner, slot, actor.getUuid(), actor.getUsername(), action, target, detail,
                null, null, false);
    }

    static Material publishIcon(PublishState state) {
        return switch (state) {
            case UNPUBLISHED -> Material.IRON_DOOR;
            case PENDING -> Material.CLOCK;
            case PUBLISHED -> Material.OAK_DOOR;
            case REJECTED -> Material.BARRIER;
        };
    }

    static String publishColor(PublishState state) {
        return switch (state) {
            case UNPUBLISHED -> "#9B8BFD";
            case PENDING -> "#fcca56";
            case PUBLISHED -> "#7BE05D";
            case REJECTED -> "#F55C5C";
        };
    }

    static String publishLabel(PublishState state) {
        return t("publish-label." + state.name().toLowerCase(Locale.ROOT));
    }

    private static Lore publishLore(HouseSettings settings) {
        Lore lore = MenuBar.lines(t("publish-lore.intro-line1"), t("publish-lore.intro-line2"), "");
        return switch (settings.publish()) {
            case UNPUBLISHED -> lore.add(MenuBar.lines(t("publish-lore.unpublished-line1"),
                    t("publish-lore.unpublished-line2"), "", t("publish-lore.unpublished-cta")));
            case PENDING -> lore.add(MenuBar.lines(t("publish-lore.pending-description"), "",
                    t("publish-lore.pending-done")));
            case PUBLISHED -> lore.add(MenuBar.lines(t("publish-lore.published-line1"),
                    t("publish-lore.published-line2"), "", t("publish-lore.published-done")));
            case REJECTED -> {
                lore.add(t("publish-lore.rejected-description"));
                if (!settings.reviewNote().isEmpty()) {
                    lore.add(t("publish-lore.rejected-reason", "reason", settings.reviewNote()));
                }
                yield lore.addEmpty().add(t("publish-lore.rejected-cta"));
            }
        };
    }

    @Override
    protected MenuGate gate() {
        return OWN_SANDBOXES;
    }
}
