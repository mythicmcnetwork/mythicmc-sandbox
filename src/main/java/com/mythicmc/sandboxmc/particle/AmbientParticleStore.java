package com.mythicmc.sandboxmc.particle;

import com.mythicmc.sandboxmc.util.AtomicWrite;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * A house's ambient particles as a JSON sidecar ({@code ambient-particles.json}); rewritten on every change so a
 * placement is never lost.
 */
public final class AmbientParticleStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(AmbientParticleStore.class);
    private static final Gson GSON = new Gson();
    private static final Type LIST_TYPE = new TypeToken<List<AmbientNode>>() {}.getType();

    private final Path file;
    private final List<AmbientNode> nodes;

    public AmbientParticleStore(Path houseDir) {
        this.file = houseDir.resolve("ambient-particles.json");
        this.nodes = load();
    }

    public List<AmbientNode> nodes() {
        return nodes;
    }

    public int count() {
        return nodes.size();
    }

    public void add(AmbientNode node) {
        nodes.add(node);
        save();
    }

    public int countInBlock(int bx, int by, int bz) {
        int c = 0;
        for (AmbientNode node : nodes) {
            if ((int) Math.floor(node.x) == bx
                    && (int) Math.floor(node.y) == by
                    && (int) Math.floor(node.z) == bz) {
                c++;
            }
        }
        return c;
    }

    public boolean removeNear(double x, double y, double z, double maxDistSq) {
        AmbientNode best = null;
        double bestSq = maxDistSq;
        for (AmbientNode node : nodes) {
            double dx = node.x - x, dy = node.y - y, dz = node.z - z;
            double d = dx * dx + dy * dy + dz * dz;
            if (d <= bestSq) {
                bestSq = d;
                best = node;
            }
        }
        if (best == null) {
            return false;
        }
        nodes.remove(best);
        save();
        return true;
    }

    public boolean save() {
        try {
            Files.createDirectories(file.getParent());
            AtomicWrite.writeString(file, GSON.toJson(nodes, LIST_TYPE));
            return true;
        } catch (IOException e) {
            LOGGER.error("Failed to write ambient particles to {}: {}", file, e.getMessage());
            return false;
        }
    }

    private List<AmbientNode> load() {
        if (!Files.exists(file)) {
            return new ArrayList<>();
        }
        try {
            List<AmbientNode> loaded = GSON.fromJson(Files.readString(file), LIST_TYPE);
            return loaded == null ? new ArrayList<>() : new ArrayList<>(loaded);
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Failed to read ambient particles from {}: {}", file, e.getMessage());
            return new ArrayList<>();
        }
    }
}
