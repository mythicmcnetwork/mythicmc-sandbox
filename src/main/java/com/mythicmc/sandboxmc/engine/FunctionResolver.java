package com.mythicmc.sandboxmc.engine;

import com.mythicmc.sandboxmc.house.House;

import java.util.Collection;
import java.util.List;

public interface FunctionResolver {

    void run(House house, String functionName, ActionContext ctx);

    Collection<String> names(House house);

    static FunctionResolver noop() {
        return new FunctionResolver() {
            @Override public void run(House house, String functionName, ActionContext ctx) { }
            @Override public Collection<String> names(House house) { return List.of(); }
        };
    }
}
