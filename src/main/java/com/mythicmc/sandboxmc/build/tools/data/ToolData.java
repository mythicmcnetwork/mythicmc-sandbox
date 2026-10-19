package com.mythicmc.sandboxmc.build.tools.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import net.minestom.server.instance.block.Block;

import java.io.IOException;
import java.util.Base64;

public final class ToolData {
    public static final Gson DATA_GSON = new GsonBuilder()
            .registerTypeAdapter(CreativePattern.class, new CreativePatternAdapter())
            .create();

    private ToolData() {
    }

    private static final class CreativePatternAdapter extends TypeAdapter<CreativePattern> {
        @Override
        public void write(JsonWriter out, CreativePattern value) throws IOException {
            if (value == null) {
                out.nullValue();
                return;
            }

            byte[] bytes = MinecraftOutputStream.toBytesSneaky(value, CreativePattern.CODEC);
            out.value(Base64.getEncoder().encodeToString(bytes));
        }

        @Override
        public CreativePattern read(JsonReader in) throws IOException {
            JsonToken token = in.peek();
            if (token == JsonToken.NULL) {
                in.nextNull();
                return null;
            }

            if (token != JsonToken.STRING) {
                in.skipValue();
                return fallbackPattern();
            }

            try {
                byte[] bytes = Base64.getDecoder().decode(in.nextString());
                return MinecraftInputStream.fromBytesSneaky(bytes, CreativePattern.CODEC);
            } catch (RuntimeException ex) {
                return fallbackPattern();
            }
        }

        private CreativePattern fallbackPattern() {
            return new SingleBlockPattern(Block.STONE);
        }
    }
}
