package com.mythicmc.sandboxmc.engine.behaviour;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.Behaviour;
import com.mythicmc.sandboxmc.engine.TriggerInstance;
import com.mythicmc.sandboxmc.engine.trigger.OnInteractTrigger;

/** Factories for common on_interact behaviours with a single onPass action. */
public final class QuickBehaviours {

    private QuickBehaviours() {
    }

    public static Behaviour openDialogueOnInteract(String dialogueId) {
        JsonObject params = new JsonObject();
        params.addProperty("dialogue", dialogueId == null ? "" : dialogueId);
        return onInteract(new ActionInstance("open_dialogue", params));
    }

    public static Behaviour giveStatOnInteract(String key, double amount) {
        JsonObject params = new JsonObject();
        params.addProperty("key", key == null ? "" : key);
        params.addProperty("amount", amount);
        return onInteract(new ActionInstance("add_stat", params));
    }

    public static Behaviour messageOnInteract(String text) {
        JsonObject params = new JsonObject();
        params.addProperty("text", text == null ? "" : text);
        return onInteract(new ActionInstance("send_message", params));
    }

    private static Behaviour onInteract(ActionInstance action) {
        Behaviour behaviour = new Behaviour();
        behaviour.trigger = new TriggerInstance(OnInteractTrigger.ID, new JsonObject());
        behaviour.onPass.add(action);
        return behaviour;
    }
}
