package com.mythicmc.sandboxmc.build.blockvolume.util;

import com.mythicmc.sandboxmc.build.support.io.MinecraftCodec;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import net.minestom.server.instance.block.Block;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class BlockCodecNoTile implements MinecraftCodec<Block> {
    private static final String MINECRAFT_ONLY = "minecraft:";

    @Override
    public void encode(Block obj, MinecraftOutputStream out) throws IOException {
        out.writeString(obj.name().replace(MINECRAFT_ONLY, ""));

        Map<String, String> properties = obj.properties();
        out.writeVarInt(properties.size());
        for (Map.Entry<String, String> entry : properties.entrySet()) {
            out.writeString(entry.getKey());
            out.writeString(entry.getValue());
        }
    }

    @Override
    public Block decode(MinecraftInputStream in) throws IOException {
        String shortName = in.readString();
        Block block = Block.fromKey(MINECRAFT_ONLY + shortName);
        if (block == null) throw new IllegalStateException("Unknown block " + shortName);

        int propertiesCount = in.readVarInt();
        Map<String, String> properties = new HashMap<>(propertiesCount);
        for (int i = 0; i < propertiesCount; ++i) {
            String key = in.readString();
            String value = in.readString();
            properties.put(key, value);
        }

        return block.withProperties(properties);
    }
}
