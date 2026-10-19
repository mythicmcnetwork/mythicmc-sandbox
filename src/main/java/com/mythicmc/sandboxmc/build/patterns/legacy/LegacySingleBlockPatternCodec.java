package com.mythicmc.sandboxmc.build.patterns.legacy;

import com.mythicmc.sandboxmc.build.blockvolume.palette.DumbPalette;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.support.io.MinecraftCodec;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;

import java.io.IOException;

public class LegacySingleBlockPatternCodec implements MinecraftCodec<SingleBlockPattern> {
    public static final LegacySingleBlockPatternCodec INSTANCE = new LegacySingleBlockPatternCodec();

    @Override
    public void encode(SingleBlockPattern pattern, MinecraftOutputStream out) throws IOException {
        DumbPalette.BLOCK_CODEC_NO_TILE.encode(pattern.getBlock(), out);
    }

    @Override
    public SingleBlockPattern decode(MinecraftInputStream in) throws IOException {
        return new SingleBlockPattern(DumbPalette.BLOCK_CODEC_NO_TILE.decode(in));
    }
}
