package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.audit.SelfAudited;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.util.NameCache;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.ArgumentWord;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.entity.Player;

import java.util.UUID;

public final class UninviteCommand extends Command implements Gated, SelfAudited {

    public UninviteCommand() {
        super("uninvite");

        setDefaultExecutor((sender, ctx) ->
                Msg.usage(sender, Strings.text("command.uninvite-command.usage")));

        ArgumentWord targetArg = ArgumentType.Word("player");
        targetArg.setSuggestionCallback((sender, ctx, suggestion) -> {
            if (!(sender instanceof Player player)) {
                return;
            }
            House house = SandboxServices.ownedHouse(player);
            if (house == null) {
                return;
            }
            for (UUID uuid : house.invites().invited()) {
                suggestion.addEntry(new SuggestionEntry(NameCache.nameNow(uuid)));
            }
        });

        addSyntax((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("command.uninvite-command.players-only"));
                return;
            }
            House house = SandboxServices.ownedHouse(player);
            if (house == null) {
                Msg.cant(player, Strings.text("command.uninvite-command.not-own-sandbox"));
                return;
            }
            String name = ctx.get(targetArg);
            Msg.info(player, Strings.text("command.uninvite-command.resolving", "name", name));
            NameCache.resolveUuid(name, uuid -> player.scheduler().scheduleNextTick(() ->
                    applyUninvite(player, house, uuid, name)));
        }, targetArg);
    }

    private static void applyUninvite(Player player, House house, UUID uuid, String name) {
        if (!player.isOnline()) {
            return;
        }
        if (!SandboxServices.canManage(player, house)) {
            Msg.cant(player, Strings.text("command.uninvite-command.manage-only"));
            return;
        }
        if (uuid == null || !house.invites().remove(uuid)) {
            Msg.notFound(player, Strings.text("command.uninvite-command.not-invited", "name", name));
            return;
        }
        AuditLog.record(house, player, AuditAction.INVITE_REVOKED, name, null);
        Msg.success(player, Strings.text("command.uninvite-command.removed", "name", name));
    }

    @Override
    public MenuGate gate() {
        return MenuGate.open("self-scoped: refuses unless you own the sandbox you stand in");
    }
}
