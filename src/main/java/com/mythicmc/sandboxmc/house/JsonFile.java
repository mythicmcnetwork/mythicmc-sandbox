package com.mythicmc.sandboxmc.house;

import com.google.gson.Gson;
import com.mythicmc.sandboxmc.util.AtomicWrite;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * A sandbox's sidecar JSON files. A corrupt or unreadable file is logged and read as absent, so one bad file costs
 * its own settings rather than the whole sandbox; a failed write is logged and reported.
 */
public final class JsonFile {

    private static final Logger LOGGER = LoggerFactory.getLogger(JsonFile.class);
    private static final Gson GSON = new Gson();

    private JsonFile() {
    }

    /** The parsed file, or null when it is missing, empty or unreadable. */
    public static <T> T read(Path file, Type type) {
        if (!Files.exists(file)) {
            return null;
        }
        try {
            return GSON.fromJson(Files.readString(file), type);
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Failed to read {}: {}", file, e.getMessage());
            return null;
        }
    }

    public static boolean write(Path file, Object value, Type type) {
        try {
            Files.createDirectories(file.getParent());
            AtomicWrite.writeString(file, GSON.toJson(value, type));
            return true;
        } catch (IOException e) {
            LOGGER.error("Failed to write {}: {}", file, e.getMessage());
            return false;
        }
    }
}
