package com.mythicmc.sandboxmc.cinematic;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import com.mythicmc.sandboxmc.sound.Sounds;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.command.builder.Command;
import net.minestom.server.entity.Player;

/**
 * {@code /cinematics}: opens the menu for the house the player stands in. Gated on SCRIPTING since a cinematic takes
 * over the camera of whoever it plays for.
 */
public final class CinematicsCommand extends Command implements Gated {

    public CinematicsCommand(HouseManager houses, CinematicStore store) {
        super("cinematics", "cinematic");

        setDefaultExecutor((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("cinematic.cinematics-command.only-players"));
                return;
            }
            House house = houses.byInstance(player.getInstance());
            if (house == null) {
                Msg.cant(player, Strings.text("cinematic.cinematics-command.no-house"));
                Sounds.fail(player);
                return;
            }
            if (!Access.can(player, Capability.SCRIPTING)) {
                Msg.cant(player, Strings.text("cinematic.cinematics-command.no-access"));
                Sounds.fail(player);
                return;
            }
            new CinematicsMenu(store, house, null).open(player);
        });
    }

    @Override
    public MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
