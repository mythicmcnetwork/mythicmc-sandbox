package com.mythicmc.sandboxmc.build.support;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

public final class EnumQuery<K, E extends Enum<E>> {
    private final Map<K, E> byKey = new HashMap<>();

    public EnumQuery(E[] values, Function<E, K> keyExtractor) {
        for (E value : values) {
            byKey.put(keyExtractor.apply(value), value);
        }
    }

    public E get(K key) {
        return byKey.get(key);
    }

    public E get(K key, E fallback) {
        return byKey.getOrDefault(key, fallback);
    }

    public static <E extends Enum<E>> E byKey(Class<E> enumClass, String key) {
        for (E value : enumClass.getEnumConstants()) {
            if (value.name().equalsIgnoreCase(key)) {
                return value;
            }
        }
        return null;
    }
}
