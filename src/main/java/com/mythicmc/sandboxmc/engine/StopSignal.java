package com.mythicmc.sandboxmc.engine;

/**
 * Control flow, singleton without a stack trace. runNested rethrows it; run swallows it at the top, so stop
 * inside a call_function acts as a return.
 */
public final class StopSignal extends RuntimeException {

    public static final StopSignal INSTANCE = new StopSignal();

    private StopSignal() {
        super(null, null, false, false);
    }
}
