package com.mythicmc.sandboxmc.engine.expr;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExprEvalTest {

    private static ExprEval.Resolver res(Map<String, String> vars) {
        return token -> {
            String name = token.substring(1, token.length() - 1);
            return vars.getOrDefault(name, "");
        };
    }

    private static final ExprEval.Resolver EMPTY = res(Map.of());

    @Test
    void arithmeticAndPrecedence() {
        assertEquals(11.0, ExprEval.number("5 + 2 * 3", EMPTY));
        assertEquals(21.0, ExprEval.number("(5 + 2) * 3", EMPTY));
        assertEquals(2.5, ExprEval.number("5 / 2", EMPTY));
        assertEquals(-3.0, ExprEval.number("-3", EMPTY));
        assertEquals(0.0, ExprEval.number("5 / 0", EMPTY)); // divide-by-zero is defined as 0
    }

    @Test
    void bareNumberIsValidExpression() {
        // The whole backward-compat promise: an old stored number still evaluates to itself.
        assertEquals(7.0, ExprEval.number("7", EMPTY));
        assertEquals(7.5, ExprEval.number("7.5", EMPTY));
    }

    @Test
    void stringConcatVsNumericAdd() {
        assertEquals("3", ExprEval.string("1 + 2", EMPTY));      // both numeric => numeric add
        assertEquals("ab", ExprEval.string("\"a\" + \"b\"", EMPTY));
        assertEquals("hi5", ExprEval.string("\"hi\" + 5", EMPTY)); // a string side => concat
    }

    @Test
    void comparisonsNumericAndString() {
        assertTrue(ExprEval.bool("10 >= 10", EMPTY));
        assertFalse(ExprEval.bool("10 > 10", EMPTY));
        assertTrue(ExprEval.bool("5 == 5.0", EMPTY));
        assertTrue(ExprEval.bool("\"gold\" == \"GOLD\"", EMPTY)); // case-insensitive string compare
        assertFalse(ExprEval.bool("\"a\" == \"b\"", EMPTY));
    }

    @Test
    void booleanLogicWithWordsAndSymbols() {
        assertTrue(ExprEval.bool("true && 1 < 2", EMPTY));
        assertTrue(ExprEval.bool("false or 1 < 2", EMPTY));
        assertFalse(ExprEval.bool("not (1 < 2)", EMPTY));
        assertTrue(ExprEval.bool("!false", EMPTY));
    }

    @Test
    void functions() {
        assertEquals(5.0, ExprEval.number("max(2, 5)", EMPTY));
        assertEquals(2.0, ExprEval.number("min(2, 5)", EMPTY));
        assertEquals(3.0, ExprEval.number("abs(-3)", EMPTY));
        assertEquals(4.0, ExprEval.number("floor(4.9)", EMPTY));
        assertEquals(5.0, ExprEval.number("clamp(9, 0, 5)", EMPTY));
        assertEquals(1.0, ExprEval.number("mod(7, 3)", EMPTY));
        assertEquals(8.0, ExprEval.number("pow(2, 3)", EMPTY));
        assertEquals("yes", ExprEval.string("if(1 < 2, \"yes\", \"no\")", EMPTY));
    }

    @Test
    void placeholdersResolveAndCoerce() {
        ExprEval.Resolver r = res(Map.of("stat_gold", "10", "player_name", "Steve"));
        assertEquals(15.0, ExprEval.number("%stat_gold% + 5", r));
        assertTrue(ExprEval.bool("%stat_gold% >= 10", r));
        assertEquals("Hi Steve", ExprEval.string("\"Hi \" + %player_name%", r));
        assertTrue(ExprEval.bool("%player_name% == Steve", r)); // bare word compares as a string
    }

    @Test
    void parseErrorsAreReported() {
        assertFalse(ExprEval.valid("5 +"));
        assertFalse(ExprEval.valid("bogus(1)"));
        assertFalse(ExprEval.valid("min(1)"));       // wrong arity
        assertFalse(ExprEval.valid("%unclosed"));
        assertTrue(ExprEval.valid("5 + 2"));
    }
}
