package com.mythicmc.sandboxmc.engine.function;

import com.mythicmc.sandboxmc.engine.ActionContext;
import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.engine.FunctionResolver;
import com.mythicmc.sandboxmc.house.House;
import net.minestom.server.instance.Instance;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class FunctionServiceImpl implements FunctionResolver {

    private static final Logger LOGGER = LoggerFactory.getLogger(FunctionServiceImpl.class);

    public static final int MAX_DEPTH = 16;

    private final FunctionStore store;

    private Function<Instance, Map<String, List<ActionInstance>>> worldFunctions = instance -> null;

    public FunctionServiceImpl(FunctionStore store) {
        this.store = store;
    }

    public void setWorldFunctions(Function<Instance, Map<String, List<ActionInstance>>> resolver) {
        this.worldFunctions = resolver != null ? resolver : (instance -> null);
    }

    @Override
    public void run(House house, String functionName, ActionContext ctx) {
        List<ActionInstance> body = house != null ? store.get(house, functionName) : null;
        if (body == null) {
            body = worldBody(ctx.instance(), functionName);
        }
        if (body == null || body.isEmpty()) {
            return;
        }
        Object raw = ctx.data("call_depth");
        int depth = raw instanceof Number n ? n.intValue() : 0;
        if (depth >= MAX_DEPTH) {
            LOGGER.warn("call_function depth limit ({}) reached at '{}' - aborting to avoid an infinite loop",
                    MAX_DEPTH, functionName);
            return;
        }
        // Copy: the editor mutates the list on the main thread. runFunction (not run) so a budget abort
        // propagates to the top-level fire; stop still ends only this function.
        ctx.engine().runFunction(new ArrayList<>(body), ctx.withData("call_depth", depth + 1));
    }

    @Override
    public Collection<String> names(House house) {
        return store.names(house);
    }

    private List<ActionInstance> worldBody(Instance instance, String functionName) {
        if (instance == null) {
            return null;
        }
        Map<String, List<ActionInstance>> worldScope = worldFunctions.apply(instance);
        return worldScope == null ? null : worldScope.get(functionName);
    }
}
