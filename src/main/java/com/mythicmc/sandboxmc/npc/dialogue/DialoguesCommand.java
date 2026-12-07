package com.mythicmc.sandboxmc.npc.dialogue;

import com.mythicmc.sandboxmc.command.SandboxCommands;
import com.mythicmc.sandboxmc.engine.Engine;
import com.mythicmc.sandboxmc.house.HouseManager;

/** {@code /dialogues [id]} opens the editor, or jumps into that dialogue's nodes. */
public final class DialoguesCommand extends SandboxCommands.HouseEditorCommand<Dialogue> {
    public DialoguesCommand(Engine engine, HouseManager houses, DialogueStore store) {
        super("npc.dialogue.dialogues-command", "not-owner", houses, store::dialogues,
                (player, house) -> new DialoguesMenu(engine, houses, store, house, 0).display(player),
                (player, house, dialogue) -> new DialogueEditMenu(engine, houses, store, house, dialogue, 0).display(player),
                "dialogues");
    }
}
