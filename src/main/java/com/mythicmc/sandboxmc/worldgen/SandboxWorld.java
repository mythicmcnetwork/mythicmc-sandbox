package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.engine.ActionInstance;
import com.mythicmc.sandboxmc.house.EntitySnapshot;
import com.mythicmc.sandboxmc.hologram.HologramEntity;
import com.mythicmc.sandboxmc.npc.dialogue.Dialogue;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.AdminMode;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.text.Msg;
import com.mythicmc.sandboxmc.worldgen.gen.BiomeFactory;
import com.mythicmc.sandboxmc.worldgen.gen.CustomBiome;
import com.mythicmc.sandboxmc.worldgen.gen.DimensionFactory;
import com.mythicmc.sandboxmc.worldgen.gen.GenContext;
import com.mythicmc.sandboxmc.worldgen.gen.GeneratorDef;
import com.mythicmc.sandboxmc.worldgen.gen.WorldInstance;
import com.mythicmc.sandboxmc.worldgen.gen.WorldMode;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.LivingEntity;
import net.minestom.server.entity.Player;
import net.minestom.server.event.Event;
import net.minestom.server.event.EventNode;
import net.minestom.server.event.instance.InstanceChunkLoadEvent;
import net.minestom.server.event.player.PlayerBlockBreakEvent;
import net.minestom.server.event.player.PlayerBlockPlaceEvent;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.instance.LightingChunk;
import net.minestom.server.instance.WorldBorder;
import net.minestom.server.instance.block.Block;
import net.minestom.server.registry.RegistryKey;
import net.minestom.server.world.DimensionType;
import net.minestom.server.world.biome.Biome;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * No chunk loader: nothing of the base is written, only the diff store persists. Decoration blocks are stamped by the
 * generator; entities are spawned when their origin chunk loads (once per chunk), and bundled dialogues and functions
 * are installed into this world's scope as chunks realize.
 */
public final class SandboxWorld {

    private static final Logger LOGGER = LoggerFactory.getLogger(SandboxWorld.class);

    private final WorldInstance world;
    private final GeneratorDef gen;
    private final InstanceContainer instance;
    private final GenContext ctx;
    private final ScatterEngine scatter;
    private final WorldDiffStore diffs;
    // Private event node: dispose() detaches every listener in one call so a rebuild does not leak them.
    private final EventNode<Event> node;
    private final Set<Long> realizedChunks = ConcurrentHashMap.newKeySet();
    // World-scoped engine content from decoration bundles, so open_dialogue / call_function resolve for NPCs in this
    // world (not a house).
    private final Map<String, Dialogue> dialogues = new ConcurrentHashMap<>();
    private final Map<String, List<ActionInstance>> functions = new ConcurrentHashMap<>();

    private SandboxWorld(WorldInstance world, GeneratorDef gen, InstanceContainer instance,
                         GenContext ctx, ScatterEngine scatter, WorldDiffStore diffs) {
        this.world = world;
        this.gen = gen;
        this.instance = instance;
        this.ctx = ctx;
        this.scatter = scatter;
        this.diffs = diffs;
        this.node = EventNode.all("world-" + instance.getUuid());
    }

    public static SandboxWorld create(WorldInstance world, GeneratorDef gen, DecorationSet set, Path dataDir) {
        return create(world, gen, set, dataDir, null);
    }

    /**
     * A rebuild passes the retiring world's live WorldDiffStore as reuseDiffs so unflushed edits survive; a first
     * load passes null and reads from disk.
     */
    public static SandboxWorld create(WorldInstance world, GeneratorDef liveDef, DecorationSet set, Path dataDir,
                                      WorldDiffStore reuseDiffs) {
        // A private snapshot: the generator menus edit the stored definition on the tick while chunk workers read
        // this one, so sharing it threw ConcurrentModificationException. Edits reach this world only through a
        // rebuild (WorldStore.applyLive).
        GeneratorDef gen = liveDef.copy();
        // Register the dimension and biomes before the instance exists. Both are content-addressed, so an unchanged
        // generator reuses them.
        RegistryKey<DimensionType> dimKey = DimensionFactory.register(gen.dimension);
        Map<String, RegistryKey<Biome>> biomeKeys = BiomeFactory.register(gen.biomes);
        GenContext ctx = new GenContext(gen, world.seed);
        ctx.setBiomeKeys(biomeKeys);

        ScatterEngine scatter = new ScatterEngine(world.seed, set, ctx);
        WorldDiffStore diffs = reuseDiffs != null ? reuseDiffs
                : new WorldDiffStore(dataDir.resolve(world.id + ".diffs.json"));

        InstanceContainer instance = MinecraftServer.getInstanceManager().createInstanceContainer(dimKey);
        instance.setChunkSupplier(LightingChunk::new);
        instance.setGenerator(new SandboxWorldGenerator(ctx, scatter, diffs));
        instance.setWorldBorder(WorldBorder.DEFAULT_BORDER
                .withDiameter(world.borderDiameter)
                .withCenter(0, 0));

        SandboxWorld instanceWorld = new SandboxWorld(world, gen, instance, ctx, scatter, diffs);
        instanceWorld.registerListeners();
        return instanceWorld;
    }

    private void registerListeners() {
        node.addListener(InstanceChunkLoadEvent.class, event -> {
            if (event.getInstance() == instance) {
                realizeChunk(event.getChunkX(), event.getChunkZ());
            }
        });

        // A placed structure is read-only; the wilderness between structures is free build.
        node.addListener(PlayerBlockPlaceEvent.class, event -> {
            if (event.getInstance() != instance) {
                return;
            }
            // Only persist edits the player may make: VisitGuard cancels a non-staff block change, but a cancelled
            // edit would still be recorded and replay on the next chunk regen. The Access check is order-independent
            // of VisitGuard's listener.
            if (event.isCancelled() || !Access.can(event.getPlayer(), Capability.BUILD)) {
                return;
            }
            var p = event.getBlockPosition();
            if (protect(event.getPlayer(), p.blockX(), p.blockY(), p.blockZ())) {
                event.setCancelled(true);
                return;
            }
            // Record the RESOLVED block, read back next tick: the placement rule (facing, shape, a door's upper half)
            // runs inside instance.placeBlock AFTER this event, so event.getBlock() is the raw default state.
            UUID author = event.getPlayer().getUuid();
            int x = p.blockX();
            int y = p.blockY();
            int z = p.blockZ();
            instance.scheduler().scheduleNextTick(() -> recordResolvedPlacement(x, y, z, author));
        });
        node.addListener(PlayerBlockBreakEvent.class, event -> {
            if (event.getInstance() != instance) {
                return;
            }
            if (event.isCancelled() || !Access.can(event.getPlayer(), Capability.BUILD)) {
                return;
            }
            var p = event.getBlockPosition();
            if (protect(event.getPlayer(), p.blockX(), p.blockY(), p.blockZ())) {
                event.setCancelled(true);
                return;
            }
            diffs.record(p.blockX(), p.blockY(), p.blockZ(), Block.AIR, event.getPlayer().getUuid());
        });

        MinecraftServer.getGlobalEventHandler().addChild(node);
    }

    /**
     * Persists the block as resolved plus the second cell of a two-tall placement (a door's or tall plant's upper
     * half).
     */
    private void recordResolvedPlacement(int x, int y, int z, UUID author) {
        Block placed = instance.getBlock(x, y, z);
        diffs.record(x, y, z, placed, author);
        if ("lower".equals(placed.getProperty("half"))) {
            diffs.record(x, y + 1, z, instance.getBlock(x, y + 1, z), author);
        }
    }

    /**
     * Detaches the event node and unregisters the instance. The shared WorldDiffStore lives on in the replacement, so
     * nothing is flushed here. Skips the unregister if players are still inside.
     */
    public void dispose() {
        // Check emptiness BEFORE detaching the node: a player still inside (the timeout path) keeps block capture and
        // decoration realization.
        if (!instance.getPlayers().isEmpty()) {
            LOGGER.warn("Not unregistering world {} instance: {} player(s) still inside",
                    world.id, instance.getPlayers().size());
            return;
        }
        MinecraftServer.getGlobalEventHandler().removeChild(node);
        // unregisterInstance unloads chunks but leaves entities behind, and the replacement realizes its own copies,
        // so despawn decoration NPCs and holograms here or a rebuild duplicates them.
        for (Entity entity : List.copyOf(instance.getEntities())) {
            entity.remove();
        }
        MinecraftServer.getInstanceManager().unregisterInstance(instance);
    }

    private boolean protect(Player player, int x, int y, int z) {
        if (player != null && AdminMode.isActive(player.getUuid())) {
            return false;
        }
        int chunkX = x >> 4;
        int chunkZ = z >> 4;
        for (DecorationPlacement placement : scatter.placementsAffecting(chunkX, chunkZ)) {
            if (placement.occupies(x, y, z)) {
                if (player != null) {
                    player.sendActionBar(Msg.plain(Msg.FAIL,
                            com.mythicmc.sandboxmc.text.Strings.text(player, "worldgen.sandbox-world.structure-protected")));
                }
                return true;
            }
        }
        return false;
    }

    private void realizeChunk(int chunkX, int chunkZ) {
        long key = ((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL);
        if (!realizedChunks.add(key)) {
            return;
        }
        for (DecorationPlacement placement : scatter.placementsForChunk(chunkX, chunkZ)) {
            installContent(placement.decoration());
            for (EntitySnapshot snapshot : DecorationStamp.worldEntities(placement)) {
                LivingEntity entity = snapshot.toLivingEntity();
                if (entity == null) {
                    continue;
                }
                Pos pos = snapshot.position();
                if (entity instanceof HologramEntity holo) {
                    entity.setInstance(instance, pos).thenRun(holo::placeHologram);
                } else {
                    entity.setInstance(instance, pos);
                }
            }
        }
    }

    private void installContent(Decoration decoration) {
        if (!decoration.bundle.dialogues.isEmpty()) {
            dialogues.putAll(decoration.bundle.dialogues);
        }
        if (!decoration.bundle.functions.isEmpty()) {
            functions.putAll(decoration.bundle.functions);
        }
    }

    public Map<String, Dialogue> dialogues() {
        return dialogues;
    }

    public Map<String, List<ActionInstance>> functions() {
        return functions;
    }

    public Pos spawnPoint() {
        return new Pos(0.5, ctx.surfaceHeight(0, 0) + 1, 0.5);
    }

    public CustomBiome biomeAt(int x, int z) {
        return ctx.biomeAt(x, z);
    }

    public WorldMode type() {
        return ctx.mode();
    }

    /**
     * The caller already checked the player may build here; this adds the decoration-footprint guard and persistence.
     */
    public boolean applyEdit(Player player, int x, int y, int z, Block block) {
        if (protect(player, x, y, z)) {
            return false;
        }
        instance.setBlock(x, y, z, block);
        diffs.record(x, y, z, block, player == null ? null : player.getUuid());
        return true;
    }

    public int decorationCount() {
        return world.decorations.size();
    }

    public int editCount() {
        return diffs.size();
    }

    public WorldInstance world() {
        return world;
    }

    /** The snapshot of the generator this world was built from; edits to the stored one show after a rebuild. */
    public GeneratorDef generator() {
        return gen;
    }

    public String id() {
        return world.id;
    }

    public String name() {
        return world.name;
    }

    public InstanceContainer instance() {
        return instance;
    }

    public WorldDiffStore diffs() {
        return diffs;
    }

    public void save() {
        diffs.save();
        LOGGER.info("Saved world {} ({} edits)", world.id, diffs.size());
    }
}
