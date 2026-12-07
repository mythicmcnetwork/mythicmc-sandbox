package com.mythicmc.sandboxmc.engine.expr;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Evaluates arithmetic, string concatenation, comparisons, boolean logic and a small function set. A bare
 * number is a valid expression. Parsed trees are immutable and cached by source string, shared across
 * houses and threads.
 */
public final class ExprEval {

    @FunctionalInterface
    public interface Resolver {
        String resolve(String placeholder);
    }

    private static final ConcurrentMap<String, Parser.Node> CACHE = new ConcurrentHashMap<>();

    private ExprEval() {
    }

    private static Value eval(String expr, Resolver resolver) {
        if (expr == null || expr.isBlank()) {
            return Value.of(0.0);
        }
        return CACHE.computeIfAbsent(expr, e -> new Parser(e).parse()).eval(resolver);
    }

    public static double number(String expr, Resolver resolver) {
        return eval(expr, resolver).asNumber();
    }

    public static boolean bool(String expr, Resolver resolver) {
        return eval(expr, resolver).asBool();
    }

    public static String string(String expr, Resolver resolver) {
        return eval(expr, resolver).asString();
    }

    public static boolean valid(String expr) {
        try {
            eval(expr, s -> s);
            return true;
        } catch (ExprException e) {
            return false;
        }
    }
}
