package com.mythicmc.sandboxmc.engine;

import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.item.Material;

import java.util.List;
import java.util.function.Supplier;

/** What fires a behaviour. The name and param labels resolve on each call so they follow a strings reload. */
public record TriggerType(String id, String nameKey, Material icon, Supplier<List<ParamSpec>> paramList)
        implements EngineType {

    public TriggerType(String id, String nameKey, Material icon) {
        this(id, nameKey, icon, List::of);
    }

    @Override
    public String displayName() {
        return Strings.text("engine.trigger." + nameKey);
    }

    @Override
    public List<ParamSpec> params() {
        return paramList.get();
    }
}
