package com.mythicmc.sandboxmc.gui;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.ArgumentWord;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.entity.Player;

public final class GuisCommand extends Command implements Gated {

    public GuisCommand(Engine engine, HouseManager houses, GuiStore guis, ComponentStore components) {
        super("guis", "customgui");

        setDefaultExecutor((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("gui.guis-command.players-only"));
                return;
            }
            House house = ownHouse(houses, player);
            if (house == null) {
                return;
            }
            new GuisMenu(engine, houses, guis, components, house, 0).display(player);
        });

        ArgumentWord idArg = ArgumentType.Word("id");
        idArg.setSuggestionCallback((sender, ctx, suggestion) -> {
            if (sender instanceof Player player) {
                House house = houses.byInstance(player.getInstance());
                if (house != null && Access.can(player, Capability.SCRIPTING)) {
                    for (String id : guis.guis(house).keySet()) {
                        suggestion.addEntry(new SuggestionEntry(id));
                    }
                }
            }
        });
        addSyntax((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("gui.guis-command.players-only"));
                return;
            }
            House house = ownHouse(houses, player);
            if (house == null) {
                return;
            }
            CustomGui gui = guis.get(house, ctx.get(idArg));
            if (gui == null) {
                Msg.notFound(player, Strings.text("gui.guis-command.not-found", "id", ctx.get(idArg)));
                return;
            }
            new GuiEditMenu(engine, houses, house, guis, components, gui).display(player);
        }, idArg);
    }

    private static House ownHouse(HouseManager houses, Player player) {
        House house = houses.byInstance(player.getInstance());
        if (house == null) {
            Msg.cant(player, Strings.text("gui.guis-command.stand-in-sandbox"));
            return null;
        }
        if (!Access.can(player, Capability.SCRIPTING)) {
            Msg.cant(player, Strings.text("gui.guis-command.not-your-sandbox"));
            return null;
        }
        return house;
    }

    @Override
    public MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
