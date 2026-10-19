package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.audit.SelfAudited;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.util.NameCache;
import net.minestom.server.MinecraftServer;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.ArgumentWord;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.entity.Player;

import java.util.List;
import java.util.UUID;

public final class InviteCommand extends Command implements Gated, SelfAudited {

    public InviteCommand() {
        super("invite");

        setDefaultExecutor((sender, ctx) -> {
            if (sender instanceof Player player) {
                listInvites(player);
            } else {
                Msg.cant(sender, Strings.text("command.invite-command.player-only"));
            }
        });

        ArgumentWord targetArg = ArgumentType.Word("player");
        targetArg.setSuggestionCallback((sender, ctx, suggestion) -> {
            for (Player online : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                suggestion.addEntry(new SuggestionEntry(online.getUsername()));
            }
        });

        addSyntax((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("command.invite-command.player-only"));
                return;
            }
            House house = SandboxServices.ownedHouse(player);
            if (house == null) {
                Msg.cant(player, Strings.text("command.invite-command.stand-in-own-sandbox"));
                return;
            }
            String name = ctx.get(targetArg);
            Msg.info(player, Strings.text("command.invite-command.resolving", "name", name));
            NameCache.resolveUuid(name, uuid -> player.scheduler().scheduleNextTick(() ->
                    applyInvite(player, house, uuid, name)));
        }, targetArg);
    }

    private static void applyInvite(Player player, House house, UUID uuid, String name) {
        if (!player.isOnline()) {
            return;
        }
        // Re-verify: the owner may have moved or handed the plot off while the name resolved.
        if (!SandboxServices.canManage(player, house)) {
            Msg.cant(player, Strings.text("command.invite-command.not-own-sandbox"));
            return;
        }
        if (uuid == null) {
            Msg.notFound(player, Strings.text("command.invite-command.player-not-found", "name", name));
            return;
        }
        if (uuid.equals(player.getUuid())) {
            Msg.cant(player, Strings.text("command.invite-command.self-invite"));
            return;
        }
        if (!house.invites().add(uuid)) {
            Msg.warn(player, Strings.text("command.invite-command.already-invited", "name", name));
            return;
        }
        AuditLog.record(house, player, AuditAction.INVITE_SENT, name, null);
        Msg.success(player, Strings.text("command.invite-command.invited", "name", name));
        Player invitee = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(uuid);
        if (invitee != null) {
            Msg.info(invitee, Strings.text("command.invite-command.notify-invitee",
                    "owner", player.getUsername()));
        }
    }

    private static void listInvites(Player player) {
        House house = SandboxServices.ownedHouse(player);
        if (house == null) {
            Msg.cant(player, Strings.text("command.invite-command.stand-in-own-sandbox-to-view"));
            return;
        }
        List<UUID> invited = house.invites().invited();
        if (invited.isEmpty()) {
            Msg.info(player, Strings.text("command.invite-command.none-invited"));
            return;
        }
        Msg.info(player, Strings.text("command.invite-command.list-header"));
        for (UUID uuid : invited) {
            Msg.line(player, Strings.text("command.invite-command.list-row", "name", NameCache.nameNow(uuid)));
        }
    }

    @Override
    public MenuGate gate() {
        return MenuGate.open("self-scoped: refuses unless you own the sandbox you stand in");
    }
}
