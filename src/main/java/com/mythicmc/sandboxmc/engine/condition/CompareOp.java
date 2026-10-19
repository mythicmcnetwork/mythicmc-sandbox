package com.mythicmc.sandboxmc.engine.condition;

import java.util.List;

/**
 * Equality uses a tiny epsilon so 5.0 == 5 matches despite float drift. An unknown symbol is treated as ==.
 */
final class CompareOp {

    static final List<String> SYMBOLS = List.of(">=", ">", "<=", "<", "==", "!=");

    private static final double EPSILON = 1.0e-9;

    private CompareOp() {
    }

    static boolean compare(double left, String op, double right) {
        return switch (op == null ? "==" : op) {
            case ">=" -> left >= right - EPSILON;
            case ">" -> left > right;
            case "<=" -> left <= right + EPSILON;
            case "<" -> left < right;
            case "!=" -> Math.abs(left - right) > EPSILON;
            default -> Math.abs(left - right) <= EPSILON;
        };
    }
}
