package com.mythicmc.sandboxmc.gui;

import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.ConditionInstance;
import com.mythicmc.sandboxmc.engine.MatchMode;

import java.util.ArrayList;
import java.util.List;

/** A non-empty override list REPLACES the component's for this placement; an empty one inherits. */
public final class GuiSlot {

    public String componentId;

    public List<ConditionInstance> conditions = new ArrayList<>();

    public MatchMode match = MatchMode.ALL;

    public List<ActionInstance> onPass = new ArrayList<>();

    public List<ActionInstance> onFail = new ArrayList<>();

    public GuiSlot() {
    }

    public GuiSlot(String componentId) {
        this.componentId = componentId;
    }

    public GuiSlot copy() {
        return COPIER.fromJson(COPIER.toJsonTree(this), GuiSlot.class);
    }

    private static final com.google.gson.Gson COPIER = new com.google.gson.Gson();

    public List<ConditionInstance> conditions() {
        if (conditions == null) {
            conditions = new ArrayList<>();
        }
        return conditions;
    }

    public List<ActionInstance> onPass() {
        if (onPass == null) {
            onPass = new ArrayList<>();
        }
        return onPass;
    }

    public List<ActionInstance> onFail() {
        if (onFail == null) {
            onFail = new ArrayList<>();
        }
        return onFail;
    }

    public MatchMode match() {
        return match != null ? match : MatchMode.ALL;
    }

    public List<ConditionInstance> effectiveConditions(GuiComponent component) {
        return !conditions().isEmpty() ? conditions() : component.conditions();
    }

    public MatchMode effectiveMatch(GuiComponent component) {
        return !conditions().isEmpty() ? match() : component.match();
    }

    public List<ActionInstance> effectiveOnPass(GuiComponent component) {
        return !onPass().isEmpty() ? onPass() : component.onPass();
    }

    public List<ActionInstance> effectiveOnFail(GuiComponent component) {
        return !onFail().isEmpty() ? onFail() : component.onFail();
    }
}
