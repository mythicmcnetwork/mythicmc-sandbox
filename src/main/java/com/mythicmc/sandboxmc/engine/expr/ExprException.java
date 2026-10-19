package com.mythicmc.sandboxmc.engine.expr;

/** Unchecked. The engine treats the action as a no-op or the condition as false and logs the message. */
public final class ExprException extends RuntimeException {

    public ExprException(String message) {
        super(message);
    }
}
