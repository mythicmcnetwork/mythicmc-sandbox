package com.mythicmc.sandboxmc.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Failure isolation for save work: a failing step is logged and the pass continues, so one bad subsystem can't cost the steps behind it.
 * {@link Throwable} is caught on purpose: a StackOverflowError or OOM in one house must not stop the others reaching disk.
 */
public final class Saves {

    private static final Logger LOGGER = LoggerFactory.getLogger(Saves.class);

    public static final int ATTEMPTS = 3;

    private Saves() {
    }

    public static void step(String what, Runnable body) {
        try {
            body.run();
        } catch (Throwable t) {
            LOGGER.error("Save step failed ({}), continuing", what, t);
        }
    }

    /**
     * Answers whether it eventually landed; a step fails by throwing or answering false.
     * No pause between attempts: saves run on the tick thread.
     */
    public static boolean retry(String what, BooleanSupplier body) {
        for (int attempt = 1; attempt <= ATTEMPTS; attempt++) {
            try {
                if (body.getAsBoolean()) {
                    if (attempt > 1) {
                        LOGGER.warn("Save step recovered ({}) on attempt {} of {}", what, attempt, ATTEMPTS);
                    }
                    return true;
                }
                LOGGER.error("Save step reported failure ({}), attempt {} of {}", what, attempt, ATTEMPTS);
            } catch (Throwable t) {
                LOGGER.error("Save step failed ({}), attempt {} of {}", what, attempt, ATTEMPTS, t);
            }
        }
        return false;
    }

    public static <T> T value(String what, Supplier<T> body, T fallback) {
        try {
            return body.get();
        } catch (Throwable t) {
            LOGGER.error("Save step failed ({}), continuing", what, t);
            return fallback;
        }
    }
}
