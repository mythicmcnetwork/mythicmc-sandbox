package com.mythicmc.sandboxmc.region;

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

/** {@code /regions} opens the {@link RegionsMenu} for the house the player stands in. */
public final class RegionsCommand extends Command implements Gated {

    public RegionsCommand(Engine engine, HouseManager houses) {
        super("regions");

        setDefaultExecutor((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("region.regions-command.only-players"));
                return;
            }
            House house = houses.byInstance(player.getInstance());
            if (house == null) {
                Msg.fail(player, Strings.text("region.regions-command.not-in-sandbox"));
                Sounds.fail(player);
                return;
            }
            // The menu edits flags, gamemode and behaviours that affect every guest, so owner, admin or a scripting
            // grant only.
            if (!Access.can(player, Capability.SCRIPTING)) {
                Msg.cant(player, Strings.text("region.regions-command.own-sandbox"));
                Sounds.fail(player);
                return;
            }
            new RegionsMenu(engine, house, null).display(player);
        });

        addSyntax((sender, ctx) -> {
            if (sender instanceof Player player) {
                RegionTool.give(player);
            } else {
                Msg.cant(sender, Strings.text("region.regions-command.only-players"));
            }
        }, net.minestom.server.command.builder.arguments.ArgumentType.Literal("tool"));
    }

    @Override
    public MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
