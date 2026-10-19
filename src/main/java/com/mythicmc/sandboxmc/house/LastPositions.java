package com.mythicmc.sandboxmc.house;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mythicmc.sandboxmc.util.AtomicWrite;
import net.minestom.server.coordinate.Pos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where each player, owner and visitors alike, last stood in one house, in {@code last-positions.json}. Recorded in
 * memory when they leave or the house saves, written with the house.
 */
public final class LastPositions {

    private static final Logger LOGGER = LoggerFactory.getLogger(LastPositions.class);
    private static final Gson GSON = new Gson();
    private static final Type SHAPE = new TypeToken<HashMap<String, Spot>>() { }.getType();

    private record Spot(double x, double y, double z, float yaw, float pitch) {
    }

    private final Map<String, Spot> spots;
    private final Path file;

    private LastPositions(Map<String, Spot> spots, Path file) {
        this.spots = spots;
        this.file = file;
    }

    public static LastPositions load(Path houseDir) {
        Path file = houseDir.resolve("last-positions.json");
        Map<String, Spot> spots = new ConcurrentHashMap<>();
        if (Files.exists(file)) {
            try {
                Map<String, Spot> loaded = GSON.fromJson(Files.readString(file), SHAPE);
                if (loaded != null) {
                    loaded.forEach((id, spot) -> {
                        if (id != null && spot != null) spots.put(id, spot);
                    });
                }
            } catch (IOException | RuntimeException e) {
                LOGGER.warn("Failed to read last positions from {}: {}", file, e.getMessage());
            }
        }
        return new LastPositions(spots, file);
    }

    public void record(UUID player, Pos pos) {
        if (player != null && pos != null) {
            spots.put(player.toString(), new Spot(pos.x(), pos.y(), pos.z(), pos.yaw(), pos.pitch()));
        }
    }

    /** Null if they have never left this house. */
    public Pos get(UUID player) {
        Spot spot = player == null ? null : spots.get(player.toString());
        return spot == null ? null : new Pos(spot.x(), spot.y(), spot.z(), spot.yaw(), spot.pitch());
    }

    public boolean save() {
        try {
            Files.createDirectories(file.getParent());
            AtomicWrite.writeString(file, GSON.toJson(new HashMap<>(spots), SHAPE));
            return true;
        } catch (IOException e) {
            LOGGER.error("Failed to write last positions to {}: {}", file, e.getMessage());
            return false;
        }
    }
}
