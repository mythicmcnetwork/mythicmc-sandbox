package com.mythicmc.sandboxmc.core.auth;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks the only members allowed to call {@code Player.getUsername()} directly. No build check reads
 * it now; it documents the rule. It is deliberately package-private so nothing outside
 * {@code com.mythicmc.sandboxmc.core.auth} can apply it.
 *
 * <p>It exists for exactly two methods, {@link Names#of} and {@link Names#real}, because the raw call
 * has to happen somewhere and this is that somewhere. Everything else goes through {@link Names}. If
 * you are reaching for this annotation, you want {@link Names#real} instead.</p>
 */
@Retention(RetentionPolicy.CLASS)
@Target({ElementType.METHOD, ElementType.CONSTRUCTOR})
@interface SuppressForbidden {
}
