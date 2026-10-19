package com.mythicmc.sandboxmc.build.support.io;

import java.io.IOException;

public interface MinecraftDecoder<T> {
    T decode(MinecraftInputStream in) throws IOException;
}
