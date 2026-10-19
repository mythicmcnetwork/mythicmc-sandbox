package com.mythicmc.sandboxmc.engine.expr;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Precedence, lowest to highest: ||, &&, equality, comparison, + -, * /, unary - !, primary. The words
 * and/or/not are accepted too.
 */
final class Parser {

    interface Node {
        Value eval(ExprEval.Resolver r);
    }

    private final List<Lexer.Token> toks;
    private int p;

    Parser(List<Lexer.Token> toks) {
        this.toks = toks;
    }

    Node parse() {
        Node n = or();
        if (peek().type() != Lexer.Type.EOF) {
            throw new ExprException("Unexpected '" + peek().text() + "'");
        }
        return n;
    }

    private Node or() {
        Node left = and();
        while (isOp("||") || isKeyword("or")) {
            next();
            Node right = and();
            Node l = left;
            left = r -> Value.of(l.eval(r).asBool() || right.eval(r).asBool());
        }
        return left;
    }

    private Node and() {
        Node left = equality();
        while (isOp("&&") || isKeyword("and")) {
            next();
            Node right = equality();
            Node l = left;
            left = r -> Value.of(l.eval(r).asBool() && right.eval(r).asBool());
        }
        return left;
    }

    private Node equality() {
        Node left = comparison();
        while (isOp("==") || isOp("!=")) {
            String op = next().text();
            Node right = comparison();
            Node l = left;
            left = r -> Value.of(compare(l.eval(r), right.eval(r), op));
        }
        return left;
    }

    private Node comparison() {
        Node left = additive();
        while (isOp("<") || isOp("<=") || isOp(">") || isOp(">=")) {
            String op = next().text();
            Node right = additive();
            Node l = left;
            left = r -> Value.of(compare(l.eval(r), right.eval(r), op));
        }
        return left;
    }

    private Node additive() {
        Node left = multiplicative();
        while (isOp("+") || isOp("-")) {
            String op = next().text();
            Node right = multiplicative();
            Node l = left;
            if (op.equals("+")) {
                // Numeric add when both read as numbers, else string concatenation.
                left = r -> {
                    Value a = l.eval(r);
                    Value b = right.eval(r);
                    return (a.numeric() && b.numeric())
                            ? Value.of(a.asNumber() + b.asNumber())
                            : Value.of(a.asString() + b.asString());
                };
            } else {
                left = r -> Value.of(l.eval(r).asNumber() - right.eval(r).asNumber());
            }
        }
        return left;
    }

    private Node multiplicative() {
        Node left = unary();
        while (isOp("*") || isOp("/")) {
            String op = next().text();
            Node right = unary();
            Node l = left;
            if (op.equals("*")) {
                left = r -> Value.of(l.eval(r).asNumber() * right.eval(r).asNumber());
            } else {
                left = r -> {
                    double d = right.eval(r).asNumber();
                    return Value.of(d == 0 ? 0 : l.eval(r).asNumber() / d);
                };
            }
        }
        return left;
    }

    private Node unary() {
        if (isOp("-")) {
            next();
            Node n = unary();
            return r -> Value.of(-n.eval(r).asNumber());
        }
        if (isOp("!") || isKeyword("not")) {
            next();
            Node n = unary();
            return r -> Value.of(!n.eval(r).asBool());
        }
        return primary();
    }

    private Node primary() {
        Lexer.Token t = peek();
        switch (t.type()) {
            case NUMBER -> {
                next();
                double v = t.num();
                return r -> Value.of(v);
            }
            case STRING -> {
                next();
                String v = t.text();
                return r -> Value.of(v);
            }
            case PLACEHOLDER -> {
                next();
                String token = t.text();
                return r -> Value.of(r.resolve(token));
            }
            case LPAREN -> {
                next();
                Node n = or();
                expect(Lexer.Type.RPAREN);
                return n;
            }
            case IDENT -> {
                return ident();
            }
            default -> throw new ExprException("Unexpected '" + t.text() + "'");
        }
    }

    private Node ident() {
        Lexer.Token t = next();
        String name = t.text();
        if (name.equalsIgnoreCase("true")) {
            return r -> Value.of(true);
        }
        if (name.equalsIgnoreCase("false")) {
            return r -> Value.of(false);
        }
        if (peek().type() == Lexer.Type.LPAREN) {
            return call(name);
        }
        // A bare word is a string literal, so `%weather% == clear` works unquoted.
        return r -> Value.of(name);
    }

    private Node call(String name) {
        expect(Lexer.Type.LPAREN);
        List<Node> args = new ArrayList<>();
        if (peek().type() != Lexer.Type.RPAREN) {
            args.add(or());
            while (peek().type() == Lexer.Type.COMMA) {
                next();
                args.add(or());
            }
        }
        expect(Lexer.Type.RPAREN);
        return func(name.toLowerCase(Locale.ROOT), args);
    }

    private Node func(String name, List<Node> a) {
        switch (name) {
            case "abs" -> { arity(name, a, 1); return r -> Value.of(Math.abs(a.get(0).eval(r).asNumber())); }
            case "floor" -> { arity(name, a, 1); return r -> Value.of(Math.floor(a.get(0).eval(r).asNumber())); }
            case "ceil" -> { arity(name, a, 1); return r -> Value.of(Math.ceil(a.get(0).eval(r).asNumber())); }
            case "round" -> { arity(name, a, 1); return r -> Value.of((double) Math.round(a.get(0).eval(r).asNumber())); }
            case "sqrt" -> { arity(name, a, 1); return r -> Value.of(Math.sqrt(a.get(0).eval(r).asNumber())); }
            case "len" -> { arity(name, a, 1); return r -> Value.of(a.get(0).eval(r).asString().length()); }
            case "min" -> { arity(name, a, 2); return r -> Value.of(Math.min(a.get(0).eval(r).asNumber(), a.get(1).eval(r).asNumber())); }
            case "max" -> { arity(name, a, 2); return r -> Value.of(Math.max(a.get(0).eval(r).asNumber(), a.get(1).eval(r).asNumber())); }
            case "pow" -> { arity(name, a, 2); return r -> Value.of(Math.pow(a.get(0).eval(r).asNumber(), a.get(1).eval(r).asNumber())); }
            case "mod" -> {
                arity(name, a, 2);
                return r -> {
                    double d = a.get(1).eval(r).asNumber();
                    return Value.of(d == 0 ? 0 : a.get(0).eval(r).asNumber() % d);
                };
            }
            case "clamp" -> {
                arity(name, a, 3);
                return r -> {
                    double v = a.get(0).eval(r).asNumber();
                    double lo = a.get(1).eval(r).asNumber();
                    double hi = a.get(2).eval(r).asNumber();
                    return Value.of(Math.max(lo, Math.min(hi, v)));
                };
            }
            case "rand" -> {
                arity(name, a, 2);
                return r -> {
                    double lo = a.get(0).eval(r).asNumber();
                    double hi = a.get(1).eval(r).asNumber();
                    if (hi < lo) { double t = lo; lo = hi; hi = t; }
                    return Value.of(lo + ThreadLocalRandom.current().nextDouble() * (hi - lo));
                };
            }
            case "randint" -> {
                arity(name, a, 2);
                return r -> {
                    long lo = (long) Math.floor(a.get(0).eval(r).asNumber());
                    long hi = (long) Math.floor(a.get(1).eval(r).asNumber());
                    if (hi < lo) { long t = lo; lo = hi; hi = t; }
                    return Value.of((double) (lo + (long) Math.floor(ThreadLocalRandom.current().nextDouble() * (hi - lo + 1))));
                };
            }
            case "if" -> {
                arity(name, a, 3);
                return r -> a.get(0).eval(r).asBool() ? a.get(1).eval(r) : a.get(2).eval(r);
            }
            default -> throw new ExprException("Unknown function '" + name + "'");
        }
    }

    private static boolean compare(Value a, Value b, String op) {
        boolean numeric = a.numeric() && b.numeric();
        int cmp = numeric ? Double.compare(a.asNumber(), b.asNumber())
                : a.asString().compareToIgnoreCase(b.asString());
        boolean eq = numeric ? Math.abs(a.asNumber() - b.asNumber()) < 1.0e-9 : cmp == 0;
        return switch (op) {
            case "==" -> eq;
            case "!=" -> !eq;
            case ">" -> cmp > 0;
            case ">=" -> cmp >= 0;
            case "<" -> cmp < 0;
            case "<=" -> cmp <= 0;
            default -> false;
        };
    }

    private static void arity(String name, List<Node> args, int n) {
        if (args.size() != n) {
            throw new ExprException(name + "() takes " + n + " argument" + (n == 1 ? "" : "s")
                    + ", got " + args.size());
        }
    }

    private Lexer.Token peek() {
        return toks.get(p);
    }

    private Lexer.Token next() {
        return toks.get(p++);
    }

    private boolean isOp(String sym) {
        Lexer.Token t = peek();
        return t.type() == Lexer.Type.OP && t.text().equals(sym);
    }

    private boolean isKeyword(String word) {
        Lexer.Token t = peek();
        return t.type() == Lexer.Type.IDENT && t.text().equalsIgnoreCase(word);
    }

    private void expect(Lexer.Type type) {
        if (peek().type() != type) {
            throw new ExprException("Expected " + type + " but got '" + peek().text() + "'");
        }
        p++;
    }
}
