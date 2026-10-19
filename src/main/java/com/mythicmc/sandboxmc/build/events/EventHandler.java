package com.mythicmc.sandboxmc.build.events;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

@Retention(RetentionPolicy.RUNTIME)
public @interface EventHandler {
    boolean ignoreCancelled() default true; // if true, will NOT run when the event is cancelled
}
