package com.mythicmc.sandboxmc.engine;

/**
 * Per-fire allowance shared by reference across every context copy. Not thread-safe on purpose: a fire runs
 * on one thread. Caps total actions and string length, throwing RunAbort.
 */
public final class RunBudget {

    public static final int MAX_STEPS = 100_000;

    public static final int MAX_STRING_LENGTH = 64 * 1024;

    private int steps;

    public int steps() {
        return steps;
    }

    public void step() {
        if (++steps > MAX_STEPS) {
            throw new RunAbort("action budget exceeded (" + MAX_STEPS
                    + ") - stopped a runaway behaviour");
        }
    }

    /** Aborts the fire past MAX_STRING_LENGTH (a string-doubling loop). */
    public String guardString(String value) {
        if (value != null && value.length() > MAX_STRING_LENGTH) {
            throw new RunAbort("value exceeded " + MAX_STRING_LENGTH
                    + " chars - stopped a runaway behaviour");
        }
        return value;
    }
}
