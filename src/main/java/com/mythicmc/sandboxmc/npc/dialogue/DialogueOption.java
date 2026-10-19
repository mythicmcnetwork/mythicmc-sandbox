package com.mythicmc.sandboxmc.npc.dialogue;

import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.ConditionInstance;
import com.mythicmc.sandboxmc.engine.MatchMode;

import java.util.ArrayList;
import java.util.List;

/**
 * One reply on a {@link DialogueNode}: hidden unless its show conditions pass, runs its actions through the Engine,
 * then jumps to {@code gotoNode} (null/blank ends the conversation). Plain mutable fields for Gson.
 */
public final class DialogueOption {

    public String label = "";

    public List<ConditionInstance> showConditions = new ArrayList<>();

    public MatchMode showMatch = MatchMode.ALL;

    public List<ActionInstance> actions = new ArrayList<>();

    public String gotoNode;

    public DialogueOption() {
    }

    public DialogueOption(String label) {
        this.label = label != null ? label : "";
    }

    /** Null-safe accessors so hand-edited or legacy JSON never NPEs the runtime. */
    public List<ConditionInstance> showConditions() {
        if (showConditions == null) {
            showConditions = new ArrayList<>();
        }
        return showConditions;
    }

    public List<ActionInstance> actions() {
        if (actions == null) {
            actions = new ArrayList<>();
        }
        return actions;
    }

    public MatchMode showMatch() {
        return showMatch != null ? showMatch : MatchMode.ALL;
    }
}
