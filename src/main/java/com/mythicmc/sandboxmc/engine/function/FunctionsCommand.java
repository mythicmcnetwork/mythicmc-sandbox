package com.mythicmc.sandboxmc.engine.function;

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

public final class FunctionsCommand extends Command implements Gated {

    public FunctionsCommand(Engine engine, HouseManager houses, FunctionStore store) {
        super("functions");

        setDefaultExecutor((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("engine.function.functions-command.players-only"));
                return;
            }
            House house = houses.byInstance(player.getInstance());
            if (house == null) {
                Msg.cant(player, Strings.text("engine.function.functions-command.no-house"));
                Sounds.fail(player);
                return;
            }
            // Functions run engine actions inside the house, so only the owner, an admin, or a scripting
            // member.
            if (!Access.can(player, Capability.SCRIPTING)) {
                Msg.cant(player, Strings.text("engine.function.functions-command.not-owner"));
                Sounds.fail(player);
                return;
            }
            new FunctionsMenu(engine, store, house, 0).open(player);
        });
    }

    @Override
    public MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
