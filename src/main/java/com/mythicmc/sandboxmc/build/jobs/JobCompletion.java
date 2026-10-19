package com.mythicmc.sandboxmc.build.jobs;

import com.mythicmc.sandboxmc.build.history.Change;

public record JobCompletion(
        boolean cancelled,
        long wallNanos,
        long cpuNanos,
        boolean hadOutOfBounds,
        Change change
) {
}
