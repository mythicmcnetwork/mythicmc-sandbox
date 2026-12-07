package com.mythicmc.sandboxmc.engine.condition;

import com.google.gson.JsonObject;
import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ConditionType;
import com.mythicmc.sandboxmc.engine.ParamSpec;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.function.Supplier;

/**
 * A condition type as data: its name key under engine.condition, icon, params and test. Params are built on each
 * call so their labels follow a strings reload. Not final only so the condition the tests register by class name can
 * be a named subclass.
 */
public class Condition implements ConditionType {

    interface Test {
        boolean test(ActionContext ctx, JsonObject params);
    }

    interface On<T> {
        boolean test(ActionContext ctx, T target, JsonObject params);
    }

    private final String id;
    private final String nameKey;
    private final Material icon;
    private final Supplier<List<ParamSpec>> params;
    private final Test test;

    Condition(String id, String nameKey, Material icon, Supplier<List<ParamSpec>> params, Test test) {
        this.id = id;
        this.nameKey = nameKey;
        this.icon = icon;
        this.params = params;
        this.test = test;
    }

    @Override public String id() { return id; }
    @Override public String displayName() { return label(nameKey); }
    @Override public Material icon() { return icon; }
    @Override public List<ParamSpec> params() { return params.get(); }
    @Override public boolean test(ActionContext ctx, JsonObject p) { return test.test(ctx, p); }

    static String label(String key) {
        return Strings.text("engine.condition." + key);
    }

    /** False for a fire with no acting player. */
    static Test player(On<Player> test) {
        return (ctx, p) -> ctx.player() != null && test.test(ctx, ctx.player(), p);
    }

    static Test instance(On<Instance> test) {
        return (ctx, p) -> ctx.instance() != null && test.test(ctx, ctx.instance(), p);
    }

    /** False for a blank stat key. */
    static Test key(On<String> test) {
        return (ctx, p) -> {
            String key = Params.str(p, "key", "");
            return !key.isBlank() && test.test(ctx, key, p);
        };
    }
}
