package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.EventCancel;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;

/** Stops the event that fired the behaviour: the hit, the break, the drop. Only region event triggers carry one. */
public final class CancelEventAction implements ActionType {

    @Override
    public String id() {
        return "cancel_event";
    }

    @Override
    public String displayName() {
        return Strings.text("engine.action.cancel-event-action.name");
    }

    @Override
    public Material icon() {
        return Material.STRUCTURE_VOID;
    }

    @Override
    public List<ParamSpec> params() {
        return List.of();
    }

    @Override
    public void execute(ActionContext ctx, JsonObject params) {
        if (!(ctx.data(EventCancel.KEY) instanceof EventCancel cancel)) {
            throw new IllegalStateException("cancel_event: this behaviour's trigger has nothing to cancel");
        }
        cancel.cancel();
    }
}
