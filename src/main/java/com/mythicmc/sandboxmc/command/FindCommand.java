package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.rank.Staff;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.util.Worlds;
import net.minestom.server.MinecraftServer;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.ArgumentWord;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.entity.Player;

public final class FindCommand extends Command implements Gated {

    private final Staff staff;

    public FindCommand(HouseManager houses, Staff staff) {
        super("find");
        this.staff = staff;

        setDefaultExecutor((sender, ctx) ->
                Msg.usage(sender, Strings.text("command.find-command.usage")));

        ArgumentWord targetArg = ArgumentType.Word("player");
        targetArg.setSuggestionCallback((sender, ctx, suggestion) -> {
            if (!(sender instanceof Player player) || !staff.isMod(player)) {
                return;
            }
            for (Player online : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                if (!online.equals(player)) {
                    suggestion.addEntry(new SuggestionEntry(online.getUsername()));
                }
            }
        });

        addSyntax((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("command.find-command.player-only"));
                return;
            }
            if (!staff.isMod(player)) {
                Msg.cant(player, Strings.text("command.find-command.no-permission"));
                Sounds.fail(player);
                return;
            }
            String name = ctx.get(targetArg);
            Player target = MinecraftServer.getConnectionManager().getOnlinePlayerByUsername(name);
            if (target == null) {
                Msg.notFound(player, Strings.text("command.find-command.not-online", "name", name));
                Sounds.fail(player);
                return;
            }
            if (target.equals(player)) {
                Msg.cant(player, Strings.text("command.find-command.cant-find-self"));
                Sounds.fail(player);
                return;
            }
            Worlds.send(player, target.getInstance(), target.getPosition());
            Sounds.success(player);
            Msg.teleport(player, Strings.text("command.find-command.found",
                    "name", target.getUsername(), "where", where(houses, target)));
        }, targetArg);
    }

    /** Owner name from online players only; never a blocking lookup on the tick. */
    private static String where(HouseManager houses, Player target) {
        House house = houses.byInstance(target.getInstance());
        if (house == null) {
            return Strings.text("command.find-command.location.elsewhere");
        }
        String slot = Strings.text("command.find-command.location.slot-suffix", "slot", house.slot());
        if (house.owner().equals(target.getUuid())) {
            return Strings.text("command.find-command.location.own") + slot;
        }
        Player owner = MinecraftServer.getConnectionManager().getOnlinePlayerByUuid(house.owner());
        if (owner != null) {
            return Strings.text("command.find-command.location.owned-by", "owner", owner.getUsername()) + slot;
        }
        return Strings.text("command.find-command.location.unknown-owner") + slot;
    }

    @Override
    public MenuGate gate() {
        return MenuGate.custom("staff.mod",
                Strings.text("command.find-command.gate.refusal"), staff::isMod);
    }
}
