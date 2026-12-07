package com.mythicmc.sandboxmc.engine.action;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.npc.Npc;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.function.Supplier;

/**
 * An action type as data: its name key under engine.action, icon, params and body. Params are built on each call
 * so their labels follow a strings reload. Not final only so the actions the tests register by class name can be
 * named subclasses.
 */
public class Action implements ActionType {

    interface Body {
        void run(ActionContext ctx, JsonObject params);
    }

    interface On<T> {
        void run(ActionContext ctx, T target, JsonObject params);
    }

    private final String id;
    private final String nameKey;
    private final Material icon;
    private final Supplier<List<ParamSpec>> params;
    private final Body body;

    Action(String id, String nameKey, Material icon, Supplier<List<ParamSpec>> params, Body body) {
        this.id = id;
        this.nameKey = nameKey;
        this.icon = icon;
        this.params = params;
        this.body = body;
    }

    @Override public String id() { return id; }
    @Override public String displayName() { return label(nameKey); }
    @Override public Material icon() { return icon; }
    @Override public List<ParamSpec> params() { return params.get(); }
    @Override public void execute(ActionContext ctx, JsonObject p) { body.run(ctx, p); }

    static String label(String key) {
        return Strings.text("engine.action." + key);
    }

    /** Skips a fire with no acting player (interval, on_spawn). */
    static Body player(On<Player> body) {
        return (ctx, p) -> {
            if (ctx.player() != null) body.run(ctx, ctx.player(), p);
        };
    }

    static Body instance(On<Instance> body) {
        return (ctx, p) -> {
            if (ctx.instance() != null) body.run(ctx, ctx.instance(), p);
        };
    }

    /** Only an NPC's own behaviours carry one. */
    static Body npc(On<Npc> body) {
        return (ctx, p) -> {
            if (ctx.data("npc") instanceof Npc npc) body.run(ctx, npc, p);
        };
    }
}
