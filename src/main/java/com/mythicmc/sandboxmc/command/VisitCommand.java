package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.house.HouseSummary;
import com.mythicmc.sandboxmc.menu.HousesMenu;
import com.mythicmc.sandboxmc.permission.AdminMode;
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

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class VisitCommand extends Command implements Gated {

    private final HouseManager houses;

    public VisitCommand(HouseManager houses) {
        super("visit");
        this.houses = houses;

        setDefaultExecutor((sender, ctx) ->
                Msg.usage(sender, Strings.text("command.visit-command.usage")));

        ArgumentWord targetArg = ArgumentType.Word("player");
        targetArg.setSuggestionCallback((sender, ctx, suggestion) -> {
            for (Player online : MinecraftServer.getConnectionManager().getOnlinePlayers()) {
                suggestion.addEntry(new SuggestionEntry(online.getUsername()));
            }
        });

        addSyntax((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("command.visit-command.players-only"));
                return;
            }
            String name = ctx.get(targetArg);
            boolean adminBypass = AdminMode.isActive(player);
            Player target = MinecraftServer.getConnectionManager().getOnlinePlayerByUsername(name);
            if (target != null) {
                if (target.getUuid().equals(player.getUuid())) {
                    Msg.cant(player, Strings.text("command.visit-command.own-sandbox"));
                    return;
                }
                openPicker(player, target.getUuid(), target.getUsername(),
                        houses.listHouses(target.getUuid()), adminBypass);
                return;
            }
            // Offline: sandboxes are stored by uuid; resolve the name off the tick.
            Msg.info(player, Strings.text("command.visit-command.resolving", "name", name));
            NameCache.resolveUuid(name, uuid -> {
                // Read the house list off the resolving thread so the disk scan never lands on the tick.
                List<HouseSummary> summaries = uuid == null ? List.of() : houses.listHouses(uuid);
                if (uuid != null && uuid.equals(player.getUuid())) {
                    player.scheduler().scheduleNextTick(() -> {
                        if (player.isOnline()) {
                            Msg.cant(player, Strings.text("command.visit-command.own-sandbox"));
                        }
                    });
                    return;
                }
                openPicker(player, uuid, name, summaries, adminBypass);
            });
        }, targetArg);
    }

    /** Resolves which slots the viewer may enter once, before the picker opens. */
    private void openPicker(Player player, UUID ownerUuid, String name, List<HouseSummary> summaries,
                            boolean adminBypass) {
        UUID viewer = player.getUuid();
        Set<Integer> enterable = new HashSet<>();
        for (HouseSummary summary : summaries) {
            if (houses.canEnter(ownerUuid, summary.slot(), viewer, adminBypass)) {
                enterable.add(summary.slot());
            }
        }
        new HousesMenu(houses, ownerUuid, name, summaries, adminBypass, enterable).open(player);
    }

    @Override
    public MenuGate gate() {
        return MenuGate.open("opens the Houses menu, which gates itself");
    }
}
