package com.mythicmc.sandboxmc.npc.dialogue;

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

/** {@code /dialogues [id]} opens the editor, or jumps into that dialogue's nodes. Owner only. */
public final class DialoguesCommand extends Command implements Gated {

    public DialoguesCommand(Engine engine, HouseManager houses, DialogueStore store) {
        super("dialogues");

        setDefaultExecutor((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("npc.dialogue.dialogues-command.players-only"));
                return;
            }
            House house = ownHouse(houses, player);
            if (house == null) {
                return;
            }
            new DialoguesMenu(engine, houses, store, house, 0).display(player);
        });

        ArgumentWord idArg = ArgumentType.Word("id");
        idArg.setSuggestionCallback((sender, ctx, suggestion) -> {
            if (sender instanceof Player player) {
                House house = houses.byInstance(player.getInstance());
                if (house != null && Access.can(player, Capability.SCRIPTING)) {
                    for (String id : store.dialogues(house).keySet()) {
                        suggestion.addEntry(new SuggestionEntry(id));
                    }
                }
            }
        });
        addSyntax((sender, ctx) -> {
            if (!(sender instanceof Player player)) {
                Msg.cant(sender, Strings.text("npc.dialogue.dialogues-command.players-only"));
                return;
            }
            House house = ownHouse(houses, player);
            if (house == null) {
                return;
            }
            Dialogue dialogue = store.get(house, ctx.get(idArg));
            if (dialogue == null) {
                Msg.notFound(player, Strings.text("npc.dialogue.dialogues-command.not-found",
                        "id", ctx.get(idArg)));
                return;
            }
            new DialogueEditMenu(engine, houses, store, house, dialogue, 0).display(player);
        }, idArg);
    }

    private static House ownHouse(HouseManager houses, Player player) {
        House house = houses.byInstance(player.getInstance());
        if (house == null) {
            Msg.cant(player, Strings.text("npc.dialogue.dialogues-command.stand-in-sandbox"));
            return null;
        }
        if (!Access.can(player, Capability.SCRIPTING)) {
            Msg.cant(player, Strings.text("npc.dialogue.dialogues-command.not-owner"));
            return null;
        }
        return house;
    }

    @Override
    public MenuGate gate() {
        return Gates.of(Capability.SCRIPTING);
    }
}
