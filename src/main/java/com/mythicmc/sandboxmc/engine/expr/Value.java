package com.mythicmc.sandboxmc.engine.expr;

/** A number or a string, kept loose so a string placeholder holding digits still behaves numerically. */
sealed interface Value {

    record Num(double value) implements Value { }

    record Str(String value) implements Value { }

    double EPSILON = 1.0e-9;

    static Value of(double n) {
        return new Num(n);
    }

    static Value of(String s) {
        return new Str(s == null ? "" : s);
    }

    static Value of(boolean b) {
        return new Num(b ? 1.0 : 0.0);
    }

    /** The number this reads as, or null for text that is not one. */
    private Double parsed() {
        return switch (this) {
            case Num n -> n.value();
            case Str s -> {
                try {
                    yield Double.parseDouble(s.value().trim());
                } catch (NumberFormatException e) {
                    yield null;
                }
            }
        };
    }

    default boolean numeric() {
        return parsed() != null;
    }

    default double asNumber() {
        Double d = parsed();
        return d == null ? 0.0 : d;
    }

    default String asString() {
        return switch (this) {
            case Str s -> s.value();
            case Num(double d) when !Double.isInfinite(d) && d == Math.rint(d) -> Long.toString((long) d);
            case Num n -> Double.toString(n.value());
        };
    }

    /** Text is true unless it is empty, "false" or a number that is zero. */
    default boolean asBool() {
        Double d = parsed();
        return switch (this) {
            case Num n -> Math.abs(n.value()) > EPSILON;
            case Str s -> !s.value().isBlank() && !s.value().trim().equalsIgnoreCase("false")
                    && (d == null || Math.abs(d) > EPSILON);
        };
    }
}
