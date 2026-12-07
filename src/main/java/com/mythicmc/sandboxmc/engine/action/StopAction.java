package com.mythicmc.sandboxmc.engine.action;

import com.mythicmc.sandboxmc.engine.StopSignal;
import net.minestom.server.item.Material;

import java.util.List;

/**
 * Unwinds through enclosing if/repeat/foreach to the behaviour; inside a called function it ends only that
 * function.
 */
public final class StopAction extends Action {

    public StopAction() {
        super("stop", "stop-action.name", Material.BARRIER, List::of, (ctx, p) -> {
            throw StopSignal.INSTANCE;
        });
    }
}
