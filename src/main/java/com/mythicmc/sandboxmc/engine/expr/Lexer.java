package com.mythicmc.sandboxmc.engine.expr;

import java.util.ArrayList;
import java.util.List;

/** There is no % modulo operator because % always opens a placeholder; use mod(a, b). */
final class Lexer {

    enum Type { NUMBER, STRING, PLACEHOLDER, IDENT, OP, LPAREN, RPAREN, COMMA, EOF }

    record Token(Type type, String text, double num) { }

    private final String s;
    private int i;

    Lexer(String s) {
        this.s = s;
    }

    List<Token> tokenize() {
        List<Token> out = new ArrayList<>();
        while (i < s.length()) {
            char c = s.charAt(i);
            switch (c) {
                case '(' -> punctuation(out, Type.LPAREN, "(");
                case ')' -> punctuation(out, Type.RPAREN, ")");
                case ',' -> punctuation(out, Type.COMMA, ",");
                case '"', '\'' -> out.add(string(c));
                case '%' -> out.add(placeholder());
                // Character classes, not single characters, so they stay as tests.
                default -> {
                    if (Character.isWhitespace(c)) {
                        i++;
                    } else if (startsNumber(c)) {
                        out.add(number());
                    } else if (Character.isLetter(c) || c == '_') {
                        out.add(ident());
                    } else {
                        out.add(operator());
                    }
                }
            }
        }
        out.add(new Token(Type.EOF, "", 0));
        return out;
    }

    private void punctuation(List<Token> out, Type type, String text) {
        out.add(new Token(type, text, 0));
        i++;
    }

    private boolean startsNumber(char c) {
        return Character.isDigit(c)
                || (c == '.' && i + 1 < s.length() && Character.isDigit(s.charAt(i + 1)));
    }

    private Token string(char quote) {
        i++;
        StringBuilder b = new StringBuilder();
        while (i < s.length() && s.charAt(i) != quote) {
            b.append(s.charAt(i));
            i++;
        }
        if (i >= s.length()) {
            throw new ExprException("Unterminated string literal");
        }
        i++;
        return new Token(Type.STRING, b.toString(), 0);
    }

    private Token placeholder() {
        i++;
        StringBuilder b = new StringBuilder("%");
        while (i < s.length() && s.charAt(i) != '%') {
            b.append(s.charAt(i));
            i++;
        }
        if (i >= s.length()) {
            throw new ExprException("Unterminated %placeholder%");
        }
        b.append('%');
        i++;
        return new Token(Type.PLACEHOLDER, b.toString(), 0);
    }

    private Token number() {
        int start = i;
        boolean dot = false;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (Character.isDigit(c)) {
                i++;
            } else if (c == '.' && !dot) {
                dot = true;
                i++;
            } else {
                break;
            }
        }
        String t = s.substring(start, i);
        return new Token(Type.NUMBER, t, Double.parseDouble(t));
    }

    private Token ident() {
        int start = i;
        while (i < s.length() && (Character.isLetterOrDigit(s.charAt(i)) || s.charAt(i) == '_')) {
            i++;
        }
        return new Token(Type.IDENT, s.substring(start, i), 0);
    }

    private Token operator() {
        if (i + 1 < s.length()) {
            String two = s.substring(i, i + 2);
            switch (two) {
                case "&&", "||", "==", "!=", "<=", ">=" -> {
                    i += 2;
                    return new Token(Type.OP, two, 0);
                }
                default -> { }
            }
        }
        char c = s.charAt(i);
        if ("+-*/<>!".indexOf(c) >= 0) {
            i++;
            return new Token(Type.OP, String.valueOf(c), 0);
        }
        throw new ExprException("Unexpected character '" + c + "'");
    }
}
