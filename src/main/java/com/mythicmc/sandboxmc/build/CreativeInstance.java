package com.mythicmc.sandboxmc.build;

import com.mythicmc.sandboxmc.bounds.BoundedInstanceContainer;
import com.mythicmc.sandboxmc.bounds.WorldBounds;
import com.mythicmc.sandboxmc.bounds.WorldBoundsService;
import com.mythicmc.sandboxmc.build.jobs.BlocksJobQueue;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.storage.datainworld.CreativeWorldStorage;
import com.mythicmc.sandboxmc.build.storage.world.WorldDef;
import com.mythicmc.sandboxmc.build.storage.world.WorldOwnerStorage;
import com.mythicmc.sandboxmc.build.ux.CreativeBossBarTask;
import com.mythicmc.sandboxmc.build.ux.messaging.CreativeBroadcaster;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Point;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.ChunkLoader;
import net.minestom.server.instance.WorldBorder;
import net.minestom.server.registry.RegistryKey;
import net.minestom.server.world.DimensionType;

import java.nio.file.Path;
import java.util.UUID;
import java.util.stream.Stream;

public class CreativeInstance extends BoundedInstanceContainer {
    private BlocksJobQueue jobQueue;
    private CreativeBossBarTask bossBarTask;

    private final CreativeWorldStorage worldStorage;
    private UUID owner;
    private WorldDef worldDef;
    private volatile boolean initialPreparation;

    /** Enter before registration: an unpublished world must not contend with the server tick. */
    public void beginInitialPreparation() {
        if (isRegistered() || !getPlayers().isEmpty())
            throw new IllegalStateException("Initial preparation requires an unpublished instance");
        initialPreparation = true;
    }

    public boolean isInitiallyPreparing() { return initialPreparation; }

    public void completeInitialPreparation() {
        if (!initialPreparation || !getPlayers().isEmpty())
            throw new IllegalStateException("Initial preparation state changed before completion");
        initialPreparation = false;
    }

    public CreativeInstance(RegistryKey<DimensionType> dimensionType, ChunkLoader loader) {
        this(dimensionType, loader, null);
    }

    public CreativeInstance(RegistryKey<DimensionType> dimensionType, ChunkLoader loader, Path dataDir) {
        super(dimensionType, loader);
        this.worldStorage = new CreativeWorldStorage(dataDir);
    }

    public CreativeWorldStorage getWorldStorage() {
        return worldStorage;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        this.worldDef = new WorldDef(getUuid(), new WorldOwnerStorage(owner));
    }

    public UUID getOwner() {
        return owner;
    }

    public WorldDef getWorldDef() {
        if (worldDef == null) {
            worldDef = new WorldDef(getUuid(), new WorldOwnerStorage(owner));
        }
        return worldDef;
    }

    public String getCuteName() {
        String hex = getWorldDef().idHex();
        return "#" + hex.substring(0, Math.min(8, hex.length()));
    }

    public synchronized BlocksJobQueue getJobQueue() {
        if (jobQueue == null) {
            jobQueue = new BlocksJobQueue(this, 25);
        }
        return jobQueue;
    }

    public synchronized boolean hasPendingJobs() {
        return jobQueue != null && !jobQueue.getJobs().isEmpty();
    }

    public synchronized void cancelJobs() {
        if (jobQueue != null) {
            jobQueue.cancelAll();
        }
    }

    // Drains the shared job queue on the instance's own tick.
    @Override
    public void tick(long time) {
        if (initialPreparation || !isWritable()) return;
        super.tick(time);
        if (jobQueue != null) {
            jobQueue.tick();
            // Created lazily so a world that never queues work allocates nothing.
            if (bossBarTask == null) {
                bossBarTask = new CreativeBossBarTask(this, jobQueue);
            }
            bossBarTask.tick();
        }
    }

    public Stream<BuildPlayer> streamPlayers() {
        return getPlayers().stream().map(BuildPlayer::of);
    }

    public Player getPlayerByUuid(UUID uuid) {
        return getPlayers().stream().filter(p -> p.getUuid().equals(uuid)).findFirst().orElse(null);
    }

    public CreativeBroadcaster broadcast() {
        return new CreativeBroadcaster(this);
    }


    public void close() {
        net.minestom.server.MinecraftServer.getInstanceManager().unregisterInstance(this);
    }

    /** Whether a <em>position</em> lies outside the plot. Use this for entities, cameras and selections. */
    public boolean isOutOfBounds(Point point) {
        WorldBounds bounds = WorldBoundsService.boundsOf(this);
        return bounds != null && !bounds.contains(point);
    }

    /**
     * Whether a block cell lies outside the plot; use for anything that writes a block. {@code maxXZ} is a
     * border plane, so the cell at x == maxXZ is outside though the position is contained. Build jobs bypass
     * {@code BoundedInstanceContainer.setBlock}, so this is the last check.
     */
    public boolean isOutOfBoundsBlock(Point point) {
        WorldBounds bounds = WorldBoundsService.boundsOf(this);
        return bounds != null && !bounds.containsBlock(point.blockX(), point.blockY(), point.blockZ());
    }

    public BlockVec getWorldCenter() {
        WorldBounds bounds = WorldBoundsService.boundsOf(this);
        if (bounds != null) {
            return new BlockVec(
                    (bounds.minX() + bounds.maxX()) / 2.0,
                    (bounds.minY() + bounds.maxY()) / 2.0,
                    (bounds.minZ() + bounds.maxZ()) / 2.0);
        }
        WorldBorder border = getWorldBorder();
        return new BlockVec(border.centerX(), 0, border.centerZ());
    }

    public net.minestom.server.coordinate.Pos getWorldSpawn() {
        BlockVec center = getWorldCenter();
        // House plots start at Y=0; the bounds' vertical midpoint is not a usable spawn.
        return new net.minestom.server.coordinate.Pos(center.blockX() + 0.5, 1, center.blockZ() + 0.5);
    }

    public WorldBorder getBoundsAsBorder() {
        return getWorldBorder();
    }
}
