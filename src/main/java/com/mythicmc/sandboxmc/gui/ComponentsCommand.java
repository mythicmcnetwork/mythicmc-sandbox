package com.mythicmc.sandboxmc.gui;

import com.mythicmc.sandboxmc.permission.Gates;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.text.Strings;
import com.mythicmc.sandboxmc.permission.Gated;
import com.mythicmc.sandboxmc.core.gui.MenuGate;
import net.minestom.server.command.builder.Command;
import net.minestom.server.command.builder.arguments.ArgumentType;
import net.minestom.server.command.builder.arguments.ArgumentWord;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.entity.Player;

public final class ComponentsCommand extends Command implements Gated {

    public ComponentsCommand(Engine engine, HouseManager houses, ComponentStore components) {
        super("components", "component");

        setDefaultExecutor((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("gui.components-command.players-only"));
                return;
            }
            House house = ownHouse(houses, player);
            if (house == null) {
                return;
            }
            new ComponentsMenu(engine, components, house, 0).display(player);
        });

        ArgumentWord idArg = ArgumentType.Word("id");
        idArg.setSuggestionCallback((sender, ctx, suggestion) -> {
            if (sender instanceof Player player) {
                House house = houses.byInstance(player.getInstance());
                if (house != null && Access.can(player, Capability.SCRIPTING)) {
                    for (String id : components.components(house).keySet()) {
                        suggestion.addEntry(new SuggestionEntry(id));
                    }
                }
            }
        });
        addSyntax((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("gui.components-command.players-only"));
                return;
            }
            House house = ownHouse(houses, player);
            if (house == null) {
                return;
            }
            GuiComponent component = components.get(house, ctx.get(idArg));
            if (component == null) {
                Msg.notFound(player, Strings.text("gui.components-command.not-found", "id", ctx.get(idArg)));
                return;
            }
            new ComponentEditMenu(engine, house, components, component,
                    p -> new ComponentsMenu(engine, components, house, 0).display(p)).display(player);
        }, idArg);
    }

    private static House ownHouse(HouseManager houses, Player player) {
        House house = houses.byInstance(player.getInstance());
        if (house == null) {
            Msg.cant(player, Strings.text("gui.components-command.stand-in-sandbox"));
            return null;
        }
        if (!Access.can(player, Capability.SCRIPTING)) {
            Msg.cant(player, Strings.text("gui.components-command.not-own-sandbox"));
            return null;
        }
        return house;
    }

    @Override
    public MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
