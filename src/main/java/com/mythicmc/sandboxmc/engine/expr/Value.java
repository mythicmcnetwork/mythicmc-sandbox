package com.mythicmc.sandboxmc.engine.expr;

/** A number or a string, kept loose so a string placeholder holding digits still behaves numerically. */
public final class Value {

    private static final double EPSILON = 1.0e-9;

    private final Double num;   // non-null => this is a number
    private final String str;   // used only when num is null

    private Value(Double num, String str) {
        this.num = num;
        this.str = str;
    }

    public static Value of(double n) {
        return new Value(n, null);
    }

    public static Value of(String s) {
        return new Value(null, s == null ? "" : s);
    }

    public static Value of(boolean b) {
        return new Value(b ? 1.0 : 0.0, null);
    }

    public boolean numeric() {
        if (num != null) {
            return true;
        }
        try {
            Double.parseDouble(str.trim());
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public double asNumber() {
        if (num != null) {
            return num;
        }
        try {
            return Double.parseDouble(str.trim());
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    public String asString() {
        if (num == null) {
            return str;
        }
        double d = num;
        if (!Double.isInfinite(d) && !Double.isNaN(d) && d == Math.rint(d)) {
            return Long.toString((long) d);
        }
        return Double.toString(d);
    }

    public boolean asBool() {
        if (num != null) {
            return Math.abs(num) > EPSILON;
        }
        String s = str.trim();
        if (s.equalsIgnoreCase("true")) {
            return true;
        }
        if (s.equalsIgnoreCase("false") || s.isEmpty()) {
            return false;
        }
        try {
            return Math.abs(Double.parseDouble(s)) > EPSILON;
        } catch (NumberFormatException e) {
            return true; // a non-empty, non-"false" string is truthy
        }
    }
}
