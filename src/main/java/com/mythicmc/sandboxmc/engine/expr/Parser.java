package com.mythicmc.sandboxmc.engine.expr;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static java.util.Map.entry;

/**
 * Precedence, lowest to highest: ||, &&, equality, comparison, + -, * /, unary - !, primary. The words
 * and/or/not are accepted too. There is no % modulo operator because % always opens a placeholder; use mod(a, b).
 */
final class Parser {

    interface Node {
        Value eval(ExprEval.Resolver r);
    }

    private enum Kind { NUMBER, STRING, PLACEHOLDER, IDENT, OP, EOF }

    private record Token(Kind kind, String text) { }

    private interface Binary {
        Value apply(Node left, Node right, ExprEval.Resolver r);
    }

    /** Group 1 is whitespace; the kind of every other group is BY_GROUP[group]. */
    private static final Pattern TOKEN = Pattern.compile("(\\p{javaWhitespace}+)"
            + "|(\\p{Nd}+(?:\\.\\p{Nd}*)?|\\.\\p{Nd}+)|\"([^\"]*)\"|'([^']*)'|(%[^%]*%)"
            + "|([\\p{L}_][\\p{L}\\p{Nd}_]*)|(&&|\\|\\||==|!=|<=|>=|[-+*/<>!(),])");
    private static final Kind[] BY_GROUP = {null, null, Kind.NUMBER, Kind.STRING, Kind.STRING, Kind.PLACEHOLDER,
            Kind.IDENT, Kind.OP};

    /** One map per precedence level, lowest first; keys are operator symbols or lower-case keywords. */
    private static final List<Map<String, Binary>> LEVELS = List.of(
            Map.of("||", Parser::or, "or", Parser::or),
            Map.of("&&", Parser::and, "and", Parser::and),
            Map.of("==", compare("=="), "!=", compare("!=")),
            Map.of("<", compare("<"), "<=", compare("<="), ">", compare(">"), ">=", compare(">=")),
            Map.of("+", Parser::plus, "-", (l, rt, r) -> Value.of(l.eval(r).asNumber() - rt.eval(r).asNumber())),
            Map.of("*", (l, rt, r) -> Value.of(l.eval(r).asNumber() * rt.eval(r).asNumber()), "/", (l, rt, r) -> {
                double d = rt.eval(r).asNumber();
                return Value.of(d == 0 ? 0 : l.eval(r).asNumber() / d);
            }));

    private record Fn(int arity, Function<List<Node>, Node> build) { }

    private static final Map<String, Fn> FUNCTIONS = Map.ofEntries(
            numeric("abs", 1, x -> Math.abs(x[0])),
            numeric("floor", 1, x -> Math.floor(x[0])),
            numeric("ceil", 1, x -> Math.ceil(x[0])),
            numeric("round", 1, x -> Math.round(x[0])),
            numeric("sqrt", 1, x -> Math.sqrt(x[0])),
            numeric("min", 2, x -> Math.min(x[0], x[1])),
            numeric("max", 2, x -> Math.max(x[0], x[1])),
            numeric("pow", 2, x -> Math.pow(x[0], x[1])),
            numeric("mod", 2, x -> x[1] == 0 ? 0 : x[0] % x[1]),
            numeric("clamp", 3, x -> Math.max(x[1], Math.min(x[2], x[0]))),
            numeric("rand", 2, x -> Math.min(x[0], x[1]) + ThreadLocalRandom.current().nextDouble() * Math.abs(x[1] - x[0])),
            numeric("randint", 2, x -> {
                long a = (long) Math.floor(x[0]);
                long b = (long) Math.floor(x[1]);
                long lo = Math.min(a, b);
                return lo + (long) Math.floor(ThreadLocalRandom.current().nextDouble() * (Math.max(a, b) - lo + 1));
            }),
            entry("len", new Fn(1, a -> r -> Value.of(a.get(0).eval(r).asString().length()))),
            entry("if", new Fn(3, a -> r -> a.get(0).eval(r).asBool() ? a.get(1).eval(r) : a.get(2).eval(r))));

    private static Map.Entry<String, Fn> numeric(String name, int arity, ToDoubleFunction<double[]> body) {
        return entry(name, new Fn(arity, a -> r -> {
            double[] x = new double[a.size()];
            for (int i = 0; i < x.length; i++) {
                x[i] = a.get(i).eval(r).asNumber();
            }
            return Value.of(body.applyAsDouble(x));
        }));
    }

    private final List<Token> toks;
    private int p;

    Parser(String source) {
        this.toks = tokenize(source);
    }

    private static List<Token> tokenize(String s) {
        List<Token> out = new ArrayList<>();
        Matcher m = TOKEN.matcher(s);
        for (int i = 0; i < s.length(); i = m.end()) {
            if (!m.region(i, s.length()).lookingAt()) {
                char c = s.charAt(i);
                throw new ExprException(c == '"' || c == '\'' ? "Unterminated string literal"
                        : c == '%' ? "Unterminated %placeholder%" : "Unexpected character '" + c + "'");
            }
            for (int g = 2; g < BY_GROUP.length; g++) {
                if (m.group(g) != null) {
                    out.add(new Token(BY_GROUP[g], m.group(g)));
                    break;
                }
            }
        }
        out.add(new Token(Kind.EOF, ""));
        return out;
    }

    Node parse() {
        Node n = binary(0);
        if (peek().kind() != Kind.EOF) {
            throw new ExprException("Unexpected '" + peek().text() + "'");
        }
        return n;
    }

    private Node binary(int level) {
        if (level == LEVELS.size()) {
            return unary();
        }
        Node left = binary(level + 1);
        for (Binary op = operator(level); op != null; op = operator(level)) {
            p++;
            Binary o = op;
            Node l = left;
            Node right = binary(level + 1);
            left = r -> o.apply(l, right, r);
        }
        return left;
    }

    /** The operator at the cursor if it belongs to this level; keywords only match as words. */
    private Binary operator(int level) {
        Token t = peek();
        boolean word = t.kind() == Kind.IDENT;
        return word || t.kind() == Kind.OP ? LEVELS.get(level).get(word ? t.text().toLowerCase(Locale.ROOT) : t.text()) : null;
    }

    private Node unary() {
        if (isOp("-")) {
            p++;
            Node n = unary();
            return r -> Value.of(-n.eval(r).asNumber());
        }
        if (isOp("!") || peek().kind() == Kind.IDENT && peek().text().equalsIgnoreCase("not")) {
            p++;
            Node n = unary();
            return r -> Value.of(!n.eval(r).asBool());
        }
        return primary();
    }

    private Node primary() {
        Token t = toks.get(p++);
        return switch (t.kind()) {
            case NUMBER -> {
                Value v = Value.of(Double.parseDouble(t.text()));
                yield r -> v;
            }
            case STRING -> r -> Value.of(t.text());
            case PLACEHOLDER -> r -> Value.of(r.resolve(t.text()));
            case IDENT -> ident(t.text());
            case OP -> {
                if (!t.text().equals("(")) {
                    throw new ExprException("Unexpected '" + t.text() + "'");
                }
                Node n = binary(0);
                expect(")");
                yield n;
            }
            case EOF -> throw new ExprException("Unexpected ''");
        };
    }

    /** true/false, a function call, or else a bare word as a string, so `%weather% == clear` works unquoted. */
    private Node ident(String name) {
        if (name.equalsIgnoreCase("true") || name.equalsIgnoreCase("false")) {
            Value v = Value.of(name.equalsIgnoreCase("true"));
            return r -> v;
        }
        if (!isOp("(")) {
            return r -> Value.of(name);
        }
        p++;
        List<Node> args = new ArrayList<>();
        while (!isOp(")") && (args.isEmpty() || isOp(","))) {
            if (!args.isEmpty()) {
                p++;
            }
            args.add(binary(0));
        }
        expect(")");
        return call(name.toLowerCase(Locale.ROOT), args);
    }

    private static Node call(String name, List<Node> a) {
        Fn fn = FUNCTIONS.get(name);
        if (fn == null) {
            throw new ExprException("Unknown function '" + name + "'");
        }
        if (a.size() != fn.arity()) {
            throw new ExprException(name + "() takes " + fn.arity() + " argument" + (fn.arity() == 1 ? "" : "s")
                    + ", got " + a.size());
        }
        return fn.build().apply(a);
    }

    private static Value or(Node l, Node rt, ExprEval.Resolver r) {
        return Value.of(l.eval(r).asBool() || rt.eval(r).asBool());
    }

    private static Value and(Node l, Node rt, ExprEval.Resolver r) {
        return Value.of(l.eval(r).asBool() && rt.eval(r).asBool());
    }

    /** Numeric add when both read as numbers, else string concatenation. */
    private static Value plus(Node l, Node rt, ExprEval.Resolver r) {
        Value a = l.eval(r);
        Value b = rt.eval(r);
        return a.numeric() && b.numeric() ? Value.of(a.asNumber() + b.asNumber()) : Value.of(a.asString() + b.asString());
    }

    /** Numbers compare with a tiny epsilon for equality; anything else compares as case-insensitive text. */
    private static Binary compare(String op) {
        return (l, rt, r) -> {
            Value a = l.eval(r);
            Value b = rt.eval(r);
            boolean numeric = a.numeric() && b.numeric();
            int cmp = numeric ? Double.compare(a.asNumber(), b.asNumber()) : a.asString().compareToIgnoreCase(b.asString());
            boolean eq = numeric ? Math.abs(a.asNumber() - b.asNumber()) < 1.0e-9 : cmp == 0;
            return Value.of(switch (op) {
                case "==" -> eq;
                case "!=" -> !eq;
                case ">" -> cmp > 0;
                case ">=" -> cmp >= 0;
                case "<" -> cmp < 0;
                default -> cmp <= 0;
            });
        };
    }

    private Token peek() {
        return toks.get(p);
    }

    private boolean isOp(String sym) {
        return peek().kind() == Kind.OP && peek().text().equals(sym);
    }

    private void expect(String sym) {
        if (!isOp(sym)) {
            throw new ExprException("Expected '" + sym + "' but got '" + peek().text() + "'");
        }
        p++;
    }
}
