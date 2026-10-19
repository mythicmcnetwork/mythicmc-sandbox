package com.mythicmc.sandboxmc.build.support;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class RandUtil {
    private RandUtil() {
    }

    public static <T> T getRandom(List<T> values) {
        if (values == null || values.isEmpty()) {
            return null;
        }
        return values.get(ThreadLocalRandom.current().nextInt(values.size()));
    }
}
