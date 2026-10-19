package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.house.PendingReview;
import com.mythicmc.sandboxmc.house.PublishState;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.rank.Staff;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.util.NameCache;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.entity.Player;

import java.util.List;
import java.util.UUID;

public final class SandboxReviewCommand extends Command implements Gated {

    public SandboxReviewCommand(HouseManager houses, Staff staff) {
        super("sandboxreview", "sbreview");

        setDefaultExecutor((sender, ctx) -> {
            if (!(sender instanceof Player player) || !staff.isMod(player)) {
                Msg.cant(sender, Strings.text("command.sandbox-review-command.staff-only"));
                return;
            }
            com.mythicmc.sandboxmc.menu.SandboxReviewMenu.openFor(player, houses, staff);
        });

        addSyntax((sender, ctx) -> {
            if (!(sender instanceof Player player) || !staff.isMod(player)) {
                Msg.cant(sender, Strings.text("command.sandbox-review-command.staff-only"));
                return;
            }
            listQueue(player, houses);
        }, ArgumentType.Literal("list"));

        var verdictArg = ArgumentType.Word("verdict").from("approve", "deny");
        var ownerArg = ArgumentType.Word("player");
        var slotArg = ArgumentType.Integer("slot");
        var reasonArg = ArgumentType.StringArray("reason");

        addSyntax((sender, ctx) -> {
            if (!(sender instanceof Player player) || !staff.isMod(player)) {
                Msg.cant(sender, Strings.text("command.sandbox-review-command.staff-only"));
                return;
            }
            Msg.cant(player, Strings.text("command.sandbox-review-command.deny-needs-reason",
                    "owner", ctx.get(ownerArg), "slot", ctx.get(slotArg)));
        }, verdictArg, ownerArg, slotArg);

        addSyntax((sender, ctx) -> {
            if (!(sender instanceof Player player) || !staff.isMod(player)) {
                Msg.cant(sender, Strings.text("command.sandbox-review-command.staff-only"));
                return;
            }
            String verdict = ctx.get(verdictArg);
            String ownerName = ctx.get(ownerArg);
            int slot = ctx.get(slotArg);
            String reason = String.join(" ", (String[]) ctx.get(reasonArg)).trim();
            decide(player, houses, verdict, ownerName, slot, reason);
        }, verdictArg, ownerArg, slotArg, reasonArg);

        addSyntax((sender, ctx) -> {
            if (!(sender instanceof Player player) || !staff.isMod(player)) {
                Msg.cant(sender, Strings.text("command.sandbox-review-command.staff-only"));
                return;
            }
            decide(player, houses, "approve", ctx.get(ownerArg), ctx.get(slotArg), "");
        }, ArgumentType.Literal("approve"), ownerArg, slotArg);

        addSyntax((sender, ctx) -> {
            if (!(sender instanceof Player player) || !staff.isMod(player)) {
                Msg.cant(sender, Strings.text("command.sandbox-review-command.staff-only"));
                return;
            }
            pick(player, houses, ctx.get(ownerArg), ctx.get(slotArg));
        }, ArgumentType.Literal("pick"), ownerArg, slotArg);
    }

    private static void listQueue(Player player, HouseManager houses) {
        // Disk walk: off the tick.
        MinecraftServer.getSchedulerManager().scheduleNextProcess(() -> {
            List<PendingReview> pending = houses.pendingReview();
            if (pending.isEmpty()) {
                Msg.info(player, Strings.text("command.sandbox-review-command.none-waiting"));
                return;
            }
            Msg.info(player, pending.size() == 1
                    ? Strings.text("command.sandbox-review-command.waiting.one", "count", pending.size())
                    : Strings.text("command.sandbox-review-command.waiting.many", "count", pending.size()));
            for (PendingReview entry : pending) {
                String owner = NameCache.nameNow(entry.owner());
                player.sendMessage(com.mythicmc.sandboxmc.core.text.Text.color(
                        Strings.text("command.sandbox-review-command.queue-row",
                                "owner", owner, "slot", entry.slot(), "name", entry.name())));
            }
        });
    }

    private static void decide(Player staffMember, HouseManager houses, String verdict,
                               String ownerName, int slot, String reason) {
        boolean approve = verdict.equalsIgnoreCase("approve");
        if (!approve && reason.isEmpty()) {
            Msg.cant(staffMember, Strings.text("command.sandbox-review-command.denial-reason-required"));
            return;
        }
        // A callback, not a return: resolving a name can reach Mojang for an offline owner.
        NameCache.resolveUuid(ownerName, owner -> {
            if (owner == null) {
                Msg.cant(staffMember, Strings.text("command.sandbox-review-command.player-not-known",
                        "owner", ownerName));
                return;
            }
            PublishState result = approve ? PublishState.PUBLISHED : PublishState.REJECTED;
            if (!houses.review(owner, slot, result, reason)) {
                Msg.cant(staffMember, Strings.text("command.sandbox-review-command.no-sandbox-in-slot",
                        "owner", ownerName, "slot", slot));
                return;
            }
            AuditLog.record(owner, slot, staffMember.getUuid(), staffMember.getUsername(),
                    AuditAction.PUBLISH_REVIEWED, approve ? "Approved" : "Denied",
                    reason.isEmpty() ? null : reason, null, null, true);
            Msg.success(staffMember, approve
                    ? Strings.text("command.sandbox-review-command.verdict.approved", "owner", ownerName, "slot", slot)
                    : Strings.text("command.sandbox-review-command.verdict.denied", "owner", ownerName, "slot", slot));
            tellOwner(owner, approve, reason);
        });
    }

    private static void pick(Player staffMember, HouseManager houses, String ownerName, int slot) {
        NameCache.resolveUuid(ownerName, owner -> {
            if (owner == null) {
                Msg.cant(staffMember, Strings.text("command.sandbox-review-command.player-not-known",
                        "owner", ownerName));
                return;
            }
            Boolean now = houses.toggleStaffPick(owner, slot);
            if (now == null) {
                Msg.cant(staffMember, Strings.text("command.sandbox-review-command.no-sandbox-in-slot",
                        "owner", ownerName, "slot", slot));
                return;
            }
            AuditLog.record(owner, slot, staffMember.getUuid(), staffMember.getUsername(),
                    AuditAction.PUBLISH_REVIEWED, now ? "Staff picked" : "Unpicked", null, null, null, true);
            Msg.success(staffMember, now
                    ? Strings.text("command.sandbox-review-command.pick.picked", "owner", ownerName, "slot", slot)
                    : Strings.text("command.sandbox-review-command.pick.unpicked", "owner", ownerName, "slot", slot));
            Player online = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(owner);
            if (online != null && now) {
                Msg.success(online, Strings.text("command.sandbox-review-command.pick.notify-owner"));
            }
        });
    }

    private static void tellOwner(UUID owner, boolean approve, String reason) {
        Player online = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(owner);
        if (online == null) {
            return;
        }
        if (approve) {
            Msg.success(online, Strings.text("command.sandbox-review-command.notify-approved"));
        } else {
            Msg.fail(online, Strings.text("command.sandbox-review-command.notify-denied", "reason", reason));
        }
    }

    @Override
    public MenuGate gate() {
        return MenuGate.open("staff only, checked per syntax against the mod weight");
    }
}
