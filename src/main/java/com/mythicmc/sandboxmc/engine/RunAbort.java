package com.mythicmc.sandboxmc.engine;

/**
 * Control flow, not an error: no stack trace, thrown on the hot path. Nested run0 rethrows it so it always
 * reaches the top-level run.
 */
public final class RunAbort extends RuntimeException {

    public RunAbort(String message) {
        super(message, null, false, false);
    }
}
