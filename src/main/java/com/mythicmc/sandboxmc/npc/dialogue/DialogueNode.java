package com.mythicmc.sandboxmc.npc.dialogue;

import java.util.ArrayList;
import java.util.List;

/**
 * One screen of a {@link Dialogue}: the NPC's text (&/hex codes and placeholders, rendered via {@code
 * ActionContext.render}) and the ordered {@link DialogueOption}s. Plain mutable fields for Gson.
 */
public final class DialogueNode {

    public String id;

    public String text = "";

    public List<DialogueOption> options = new ArrayList<>();

    public DialogueNode() {
    }

    public DialogueNode(String id) {
        this.id = id;
        this.text = "";
    }

    public List<DialogueOption> options() {
        if (options == null) {
            options = new ArrayList<>();
        }
        return options;
    }
}
