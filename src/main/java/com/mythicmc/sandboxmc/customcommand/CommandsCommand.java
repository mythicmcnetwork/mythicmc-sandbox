package com.mythicmc.sandboxmc.customcommand;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

public final class CommandsCommand extends Command implements Gated {

    public CommandsCommand(Engine engine, HouseManager houses, CommandBehaviourStore store) {
        super("commands");

        setDefaultExecutor((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("customcommand.commands-command.players-only"));
                return;
            }
            if (!Access.can(player, Capability.SCRIPTING)) {
                player.sendActionBar(Msg.plain(Msg.FAIL,
                        Strings.text("customcommand.commands-command.not-own-sandbox")));
                Sounds.fail(player);
                return;
            }
            House house = houses.byInstance(player.getInstance());
            if (house == null) {
                player.sendActionBar(Msg.plain(Msg.FAIL,
                        Strings.text("customcommand.commands-command.no-house")));
                Sounds.fail(player);
                return;
            }
            new CommandsMenu(engine, store, house, 0).open(player);
        });
    }

    @Override
    public MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
