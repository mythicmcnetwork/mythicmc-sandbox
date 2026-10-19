package com.mythicmc.sandboxmc.build.menu.util;

import com.mythicmc.sandboxmc.build.mode.BuildPlayer;

import java.util.function.BiConsumer;

public interface CreativeConsumer<T> extends BiConsumer<BuildPlayer, T> {
    static <T> CreativeConsumer<T> empty() {
        return (_, _) -> {};
    }
}
