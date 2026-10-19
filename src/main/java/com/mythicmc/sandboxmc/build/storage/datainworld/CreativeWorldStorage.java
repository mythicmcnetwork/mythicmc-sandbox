package com.mythicmc.sandboxmc.build.storage.datainworld;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mythicmc.sandboxmc.build.storage.datainworld.waypoints.WaypointStorage;
import com.mythicmc.sandboxmc.build.storage.datainworld.waypoints.WaypointsStorage;
import com.mythicmc.sandboxmc.build.storage.datainworld.world.CreativeTimeStorage;
import com.mythicmc.sandboxmc.build.storage.datainworld.world.CreativeWeatherStorage;
import com.mythicmc.sandboxmc.build.support.StorageBlockVec;
import com.mythicmc.sandboxmc.util.AtomicWrite;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

public class CreativeWorldStorage {
    private static final Logger LOGGER = LoggerFactory.getLogger(CreativeWorldStorage.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String WAYPOINTS_FILE = "build-waypoints.json";

    private final StorageBlockVec worldCenter = new StorageBlockVec(10_000, 41, 10_000);
    private final WaypointsStorage waypoints = new WaypointsStorage();
    private final CreativeWeatherStorage weather = new CreativeWeatherStorage();
    private final CreativeTimeStorage time = new CreativeTimeStorage();

    private CreativeWorldSize worldSize = CreativeWorldSize.SEVEN_X_SEVEN;
    private boolean canCommandJoin = true;
    private final Path waypointsFile;

    public CreativeWorldStorage() {
        this(null);
    }

    public CreativeWorldStorage(Path dataDir) {
        this.waypointsFile = dataDir == null ? null : dataDir.resolve(WAYPOINTS_FILE);
        loadWaypoints();
    }

    private void loadWaypoints() {
        if (waypointsFile == null || !Files.isRegularFile(waypointsFile)) {
            return;
        }
        try {
            WaypointStorage[] loaded = GSON.fromJson(Files.readString(waypointsFile), WaypointStorage[].class);
            if (loaded != null) {
                waypoints.addAll(Arrays.asList(loaded));
            }
        } catch (IOException | RuntimeException e) {
            AtomicWrite.failIfStrict(e);
            LOGGER.error("Failed to load waypoints from {}", waypointsFile, e);
        }
    }

    public synchronized boolean save() {
        if (waypointsFile == null) {
            return true; // nothing to write is not a failure
        }
        try {
            AtomicWrite.writeString(waypointsFile, GSON.toJson(waypoints.getList()));
            return true;
        } catch (IOException e) {
            AtomicWrite.failIfStrict(e);
            throw new UncheckedIOException("Failed to save waypoints to " + waypointsFile, e);
        }
    }

    public StorageBlockVec getWorldCenter() {
        return worldCenter;
    }

    public WaypointsStorage getWaypoints() {
        return waypoints;
    }


    public CreativeWeatherStorage getWeather() {
        return weather;
    }

    public CreativeTimeStorage getTime() {
        return time;
    }

    public CreativeWorldSize getWorldSize() {
        return worldSize;
    }

    public void setWorldSize(CreativeWorldSize worldSize) {
        this.worldSize = worldSize;
    }

    public boolean canCommandJoin() {
        return canCommandJoin;
    }

    public void setCanCommandJoin(boolean canCommandJoin) {
        this.canCommandJoin = canCommandJoin;
    }
}
