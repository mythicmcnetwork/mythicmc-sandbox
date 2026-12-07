package com.mythicmc.sandboxmc.engine.trigger;

/**
 * A wired block turns on: a button or lever pressed, a plate stepped on, or a redstone signal arriving. The
 * presser is the context player, null when a signal did it. Fired by the redstone tick.
 */
public final class OnBlockPoweredTrigger {

    public static final String ID = "block_powered";

    private OnBlockPoweredTrigger() {
    }
}
