package com.mythicmc.sandboxmc.build.blockvolume;

import com.mythicmc.sandboxmc.build.support.io.MinecraftCodec;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import com.mythicmc.sandboxmc.build.blockvolume.impl.BlockArray;
import com.mythicmc.sandboxmc.build.blockvolume.impl.BlockEmpty;
import com.mythicmc.sandboxmc.build.blockvolume.impl.BlockMap;
import com.mythicmc.sandboxmc.build.blockvolume.impl.BlockUniform;

import java.io.IOException;

public class BlockVolumeCodec implements MinecraftCodec<BlockVolume> {
    public static final BlockVolumeCodec INSTANCE = new BlockVolumeCodec();

    private static final int VERSION = 2;

    @Override
    public void encode(BlockVolume obj, MinecraftOutputStream out) throws IOException {
        out.writeByte(VERSION);

        switch (obj) {
            // Encoded as a BlockArray so existing readers decode it unchanged.
            case BlockUniform uniform -> {
                out.writeByte(1);
                BlockArray.CODEC_V2.encode(uniform.toBlockArray(), out);
            }
            case BlockEmpty _ -> out.writeByte(0);
            case BlockArray blockArray -> {
                out.writeByte(1);
                BlockArray.CODEC_V2.encode(blockArray, out);
            }
            case BlockMap blockMap -> {
                out.writeByte(2);
                BlockMap.CODEC_V2.encode(blockMap, out);
            }
            case null -> throw new IllegalArgumentException("Cannot encode a null volume");
            default -> throw new IllegalArgumentException("Missing codec for " + obj.getClass().getName());
        }
    }

    @Override
    public BlockVolume decode(MinecraftInputStream in) throws IOException {
        int version = in.readByte();
        if (version > VERSION) throw new IllegalStateException("Unsupported version " + version + ", we are " + VERSION);

        byte type = in.readByte();
        MinecraftCodec<? extends BlockVolume> codec = switch (type) {
            case 0 -> null;
            case 1 -> switch (version) {
                case 1 -> BlockArray.CODEC_V1;
                case 2 -> BlockArray.CODEC_V2;
                default -> throw new IllegalStateException("Unexpected version: " + version);
            };
            case 2 -> switch (version) {
                case 1 -> BlockMap.CODEC_V1;
                case 2 -> BlockMap.CODEC_V2;
                default -> throw new IllegalStateException("Unexpected version: " + version);
            };
            default -> throw new IllegalStateException("Unknown volume type " + type);
        };

        return codec == null ? new BlockEmpty() : codec.decode(in);
    }
}
