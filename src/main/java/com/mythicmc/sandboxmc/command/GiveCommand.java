package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.audit.AuditAction;
import com.mythicmc.sandboxmc.audit.AuditLog;
import com.mythicmc.sandboxmc.audit.SelfAudited;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.item.MaterialCatalog;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.plot.Plots;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minestom.server.MinecraftServer;
import net.minestom.server.command.CommandSender;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.ArgumentWord;
import net.minestom.server.command.builder.arguments.number.ArgumentInteger;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.component.DataComponents;
import net.minestom.server.entity.Player;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;

public final class GiveCommand extends Command implements Gated, SelfAudited {

    private static final int MAX_COUNT = 2304;

    public GiveCommand(HouseManager houses) {
        super("give");

        setDefaultExecutor((sender, ctx) ->
                Msg.usage(sender, Strings.text("command.give-command.usage")));

        ArgumentWord targetArg = ArgumentType.Word("player");
        targetArg.setSuggestionCallback((sender, ctx, suggestion) -> {
            if (!(sender instanceof Player player)) {
                return;
            }
            for (Player online : player.getInstance().getPlayers()) {
                suggestion.addEntry(new SuggestionEntry(online.getUsername()));
            }
        });

        ArgumentWord itemArg = ArgumentType.Word("item");
        itemArg.setSuggestionCallback((sender, ctx, suggestion) -> {
            House house = senderHouse(sender, houses);
            if (house != null) {
                for (int id : house.customItems().ids()) {
                    suggestion.addEntry(new SuggestionEntry("#" + id, describe(house.customItems().get(id))));
                }
            }
            for (Material material : MaterialCatalog.ALL) {
                suggestion.addEntry(new SuggestionEntry(material.key().value()));
            }
        });

        ArgumentInteger countArg = ArgumentType.Integer("count");

        addSyntax((sender, ctx) -> give(sender, houses, ctx.get(targetArg), ctx.get(itemArg), 1),
                targetArg, itemArg);
        addSyntax((sender, ctx) -> give(sender, houses, ctx.get(targetArg), ctx.get(itemArg), ctx.get(countArg)),
                targetArg, itemArg, countArg);
    }

    private static void give(CommandSender sender, HouseManager houses, String targetName, String itemToken, int count) {
        if (!(sender instanceof Player player)) {
            Msg.cant(sender, Strings.text("command.give-command.player-only"));
            return;
        }
        if (!Access.can(player, Capability.BUILD)) {
            Msg.cant(player, Strings.text("command.give-command.not-own-sandbox"));
            return;
        }
        Player target = MinecraftServer.getConnectionManager().getOnlinePlayerByUsername(targetName);
        if (target == null) {
            Msg.notFound(player, Strings.text("command.give-command.not-online", "name", targetName));
            return;
        }
        // Items belong to the plot: a target in another sandbox would carry them out of this one.
        if (target.getInstance() != player.getInstance()) {
            Msg.notFound(player, Strings.text("command.give-command.not-here", "name", target.getUsername()));
            return;
        }
        int amount = Math.max(1, Math.min(count, MAX_COUNT));
        ItemStack item = resolveItem(senderHouse(sender, houses), itemToken, amount);
        if (item == null) {
            Msg.fail(player, Strings.text("command.give-command.unknown-item", "item", itemToken));
            return;
        }
        if (!Plots.context(target).give(item)) {
            Msg.fail(player, Strings.text("command.give-command.inventory-full", "name", target.getUsername()));
            return;
        }
        AuditLog.record(player, AuditAction.ITEM_SPAWNED, itemToken,
                amount + "x to " + target.getUsername());
        Msg.success(player, Strings.text("command.give-command.gave",
                "amount", amount, "item", itemToken, "target", target.getUsername()));
        if (target != player) {
            Msg.success(target, Strings.text("command.give-command.received",
                    "amount", amount, "item", itemToken));
        }
    }

    private static ItemStack resolveItem(House house, String token, int count) {
        if (token.startsWith("#")) {
            try {
                int id = Integer.parseInt(token.substring(1));
                if (house != null && house.customItems().exists(id)) {
                    return house.customItems().get(id).withAmount(count);
                }
            } catch (NumberFormatException ignored) {
            }
            return null;
        }
        String key = token.contains(":") ? token.toLowerCase() : "minecraft:" + token.toLowerCase();
        Material material = Material.fromKey(key);
        return material == null ? null : ItemStack.of(material, count);
    }

    private static House senderHouse(CommandSender sender, HouseManager houses) {
        if (!(sender instanceof Player player)) {
            return null;
        }
        House house = houses.byInstance(player.getInstance());
        return house != null && Access.can(player, Capability.BUILD) ? house : null;
    }

    private static Component describe(ItemStack item) {
        if (item == null) {
            return Component.text(Strings.text("command.give-command.tooltip-unknown"), NamedTextColor.GRAY);
        }
        Component name = item.get(DataComponents.CUSTOM_NAME, null);
        return name != null ? name : Component.text(MaterialCatalog.prettyName(item.material()), NamedTextColor.GRAY);
    }

    @Override
    public MenuGate gate() {
        return Gates.of(Capability.BUILD);
    }
}
