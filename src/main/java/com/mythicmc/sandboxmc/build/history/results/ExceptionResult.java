package com.mythicmc.sandboxmc.build.history.results;

public record ExceptionResult(
        Throwable throwable
) implements ChangeResult {
}
