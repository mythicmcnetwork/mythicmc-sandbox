package com.mythicmc.sandboxmc.build.support.io.codecs;

import com.mythicmc.sandboxmc.build.support.io.MinecraftCodec;
import net.minestom.server.coordinate.Pos;

public final class MinestomCodecs {
    private MinestomCodecs() {}

    public static final MinecraftCodec<Pos> POS = new PosCodec();
}
