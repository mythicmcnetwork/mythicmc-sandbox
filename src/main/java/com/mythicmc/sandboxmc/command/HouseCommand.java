package com.mythicmc.sandboxmc.command;

import com.mythicmc.sandboxmc.house.HouseVisits;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.house.LastHouseStore;
import com.mythicmc.sandboxmc.menu.MySandboxesMenu;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.util.Worlds;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.number.ArgumentInteger;
import net.minestom.server.entity.Player;

public final class HouseCommand extends Command implements Gated {

    public HouseCommand(HouseManager houses, LastHouseStore lastHouses) {
        super("sandbox", "home");

        setDefaultExecutor((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.usage(sender, Strings.text("command.house-command.usage", "max", HouseManager.MAX_SLOTS));
                return;
            }
            MySandboxesMenu.openFor(player);
        });

        ArgumentInteger slotArg = ArgumentType.Integer("slot");
        addSyntax((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("command.house-command.player-only"));
                return;
            }
            int slot = ctx.get(slotArg);
            if (!HouseManager.isValidSlot(slot)) {
                Msg.fail(player, Strings.text("command.house-command.invalid-slot", "max", HouseManager.MAX_SLOTS));
                return;
            }
            HouseVisits.prepare(player, houses, player.getUuid(), slot, house -> {
                Worlds.send(player, house.instance(), house.arrival(player, house.worldSpawn()));
                lastHouses.set(player.getUuid(), slot);
                Msg.teleport(player, Strings.text("command.house-command.welcome", "slot", slot));
            });
        }, slotArg);
    }

    @Override
    public MenuGate gate() {
        return MenuGate.open("your own sandbox slots only, by number or from the picker");
    }
}
