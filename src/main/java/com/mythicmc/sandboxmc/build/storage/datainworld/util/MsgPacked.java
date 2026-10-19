package com.mythicmc.sandboxmc.build.storage.datainworld.util;

import com.google.gson.Gson;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class MsgPacked<T> {
    private static final Gson GSON = new Gson();

    private byte[] serialized;
    private final Class<T> clazz;
    private transient T live;

    public MsgPacked(T obj, Class<T> clazz) {
        this.clazz = clazz;
        this.live = obj;
        this.serialized = GSON.toJson(obj).getBytes(StandardCharsets.UTF_8);
    }

    public MsgPacked(byte[] serialized, Class<T> clazz) {
        this.serialized = serialized;
        this.clazz = clazz;
    }

    public byte[] getSerialized() {
        return serialized;
    }

    public T read() throws IOException {
        if (live != null) {
            return live;
        }
        return GSON.fromJson(new String(serialized, StandardCharsets.UTF_8), clazz);
    }
}
