package com.mythicmc.sandboxmc.worldedit;

import com.mythicmc.sandboxmc.bounds.WorldBoundsService;
import com.mythicmc.sandboxmc.build.blockchange.ChunkResends;
import com.mythicmc.sandboxmc.build.mode.BuildMode;
import com.mythicmc.sandboxmc.build.mode.BuildPlayer;
import com.mythicmc.sandboxmc.build.support.ChunkReads;
import com.mythicmc.sandboxmc.build.selection.TwoCuboidSelection;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import com.mythicmc.sandboxmc.region.RegionBox;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Chunk;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * Blueprint capture and paste: copies the Build Mode selection to a {@link Clipboard} and stamps one back into a plot.
 * A batch write bypasses the place-event guards, so every write is clamped to the plot's {@link WorldBoundsService} box
 * ({@link #place}) and pastes are volume-capped ({@link #MAX_EDIT_VOLUME}).
 * It also bypasses {@code instance.setBlock}, which sends a packet per block (no light) and runs neighbour rules (a fluid paste
 * schedules a tick per cell). {@link #place} writes straight into the chunk and each paste queues every touched chunk for a
 * whole-chunk resend ({@link #resendChunks}), so the client sees the final state and static pastes never flow.
 */
public final class WorldEdit {

    /**
     * Hard ceiling on blocks touched by one paste. Pastes run on the tick thread, so it stays well below the plot
     * volume to avoid the watchdog (a 63-block cube).
     */
    static final long MAX_EDIT_VOLUME = 250_000;

    private WorldEdit() {
    }

    /** The player's Build Mode selection as a {@link RegionBox}, or null if incomplete or made in another instance. */
    public static RegionBox selectionBox(Player player, Instance instance) {
        return BuildMode.selectionBox(player, instance);
    }

    record BuildSelection(BlockVec min, BlockVec max, long volume) {
    }

    /**
     * The completed selection in {@code house} as normalised min/max corners, or null after messaging why. The single
     * selection source for saving a blueprint.
     */
    static BuildSelection buildSelection(Player player, House house) {
        if (!(BuildPlayer.of(player).getSelection() instanceof TwoCuboidSelection selection)) {
            Feedback.error(player, "Make a full selection first with the Selection tool in Build Mode.");
            return null;
        }
        if (selection.mask() != null) {
            Feedback.error(player, "Use Copy/Paste for irregular selections. Blueprint export requires a regular box selection.");
            return null;
        }
        if (player.getInstance() != house.instance()) {
            Feedback.error(player, "Your selection is in another sandbox, reselect it here.");
            return null;
        }
        Vec p1 = selection.getPos1();
        Vec p2 = selection.getPos2();
        BlockVec min = new BlockVec(
                Math.min(p1.blockX(), p2.blockX()),
                Math.min(p1.blockY(), p2.blockY()),
                Math.min(p1.blockZ(), p2.blockZ()));
        BlockVec max = new BlockVec(
                Math.max(p1.blockX(), p2.blockX()),
                Math.max(p1.blockY(), p2.blockY()),
                Math.max(p1.blockZ(), p2.blockZ()));
        long volume = (long) (max.blockX() - min.blockX() + 1)
                * (max.blockY() - min.blockY() + 1)
                * (max.blockZ() - min.blockZ() + 1);
        return new BuildSelection(min, max, volume);
    }

    static boolean exceedsCap(Player player, long volume) {
        if (volume > MAX_EDIT_VOLUME) {
            Feedback.error(player, "Selection too large: " + Feedback.commas(volume)
                    + " blocks, max " + Feedback.commas(MAX_EDIT_VOLUME) + ".");
            return true;
        }
        return false;
    }

    /** The house the player may build in where they stand, or {@code null} quietly (no message). */
    public static House buildHouse(Player player, HouseManager houses) {
        if (!Access.can(player, Capability.WORLDEDIT)) {
            return null;
        }
        return houses.byInstance(player.getInstance());
    }

    public record BlueprintCapture(Clipboard clip, long volume) {
    }

    /**
     * Captures the selection in {@code house} into a clipboard anchored on its min corner, or null after messaging why.
     */
    public static BlueprintCapture captureSelection(Player player, House house) {
        BuildSelection sel = buildSelection(player, house);
        if (sel == null || exceedsCap(player, sel.volume())) {
            return null;
        }
        BlockVec min = sel.min();
        return new BlueprintCapture(Clipboard.capture(house.instance(), min, sel.max(), min), sel.volume());
    }

    /** Every cell a paste changed, what it held before and what it holds now: the paste's undo record. */
    public record Pasted(Map<BlockVec, Block> before, Map<BlockVec, Block> after) {
        public int count() {
            return after.size();
        }
    }

    /**
     * Stamps a blueprint into {@code house} with its corner at the player's feet. Returns what changed, or null after
     * messaging that it exceeds the per-edit cap.
     */
    public static Pasted pasteBlueprint(Player player, House house, Clipboard clip, long volume) {
        if (exceedsCap(player, volume)) {
            return null;
        }
        return paste(house, clip, blockOf(player.getPosition()));
    }

    static Pasted paste(House house, Clipboard clip, BlockVec origin) {
        Instance instance = house.instance();
        Map<BlockVec, Block> changed = new HashMap<>();
        Map<BlockVec, Block> after = new HashMap<>();
        for (int i = 0; i < clip.dx; i++) {
            for (int j = 0; j < clip.dy; j++) {
                for (int k = 0; k < clip.dz; k++) {
                    Block block = clip.at(i, j, k);
                    if (block.isAir()) {
                        continue;
                    }
                    if (block.registry().isBlockEntity()) {
                        continue; // tile-entities (chests, banners...) are banned: a wall of them lags the server
                    }
                    place(instance, changed, after,
                            origin.blockX() + clip.ox + i,
                            origin.blockY() + clip.oy + j,
                            origin.blockZ() + clip.oz + k,
                            block);
                }
            }
        }
        if (!changed.isEmpty()) {
            resendChunks(instance, changed.keySet());
        }
        return new Pasted(changed, after);
    }

    /**
     * One write for a batch edit outside a paste (a region reset): same plot clamp, identity skip and direct chunk write
     * as {@link #place}, with the chunk queued for resend. Returns whether the block changed.
     */
    public static boolean writeClamped(Instance instance, int x, int y, int z, Block next) {
        if (!WorldBoundsService.allowsBlock(instance, x, y, z)) {
            return false;
        }
        if (next.compare(ChunkReads.block(instance, x, y, z), Block.Comparator.IDENTITY)) {
            return false;
        }
        writeDirect(instance, x, y, z, next);
        ChunkResends.markBlock(instance, x, z);
        return true;
    }

    /** One guarded write; {@code changed} collects positions written, to dedupe and drive the chunk resend. */
    private static void place(Instance instance, Map<BlockVec, Block> changed, Map<BlockVec, Block> after,
                              int x, int y, int z, Block next) {
        if (next == null) {
            return;
        }
        BlockVec at = new BlockVec(x, y, z);
        // Use the block-cell check, not the looser position check: writeDirect skips the container's allowsBlock guard,
        // so this stops a paste spilling one cell past the plot wall.
        if (!WorldBoundsService.allowsBlock(instance, x, y, z)) {
            return;
        }
        Block current = ChunkReads.block(instance, x, y, z);
        // Compare full identity (id, state, nbt); the default compare(Block) is ID-only.
        if (next.compare(current, Block.Comparator.IDENTITY)) {
            return;
        }
        changed.putIfAbsent(at, current);
        after.put(at, next);
        writeDirect(instance, x, y, z, next);
    }

    /**
     * Writes one block straight into its chunk with no block-change packet and no neighbour cascade (a fluid paste would otherwise
     * schedule a tick per cell). The caller must {@link #resendChunks} every touched chunk or the client never sees the write.
     * A chunk that is not loaded falls back to the normal packet path.
     */
    private static void writeDirect(Instance instance, int x, int y, int z, Block block) {
        Chunk chunk = instance.getChunk(x >> 4, z >> 4);
        if (chunk == null) {
            instance.setBlock(x, y, z, block, false);
            return;
        }
        chunk.lockWriteLock();
        try {
            chunk.setBlock(x, y, z, block);
        } finally {
            chunk.unlockWriteLock();
        }
    }

    /**
     * Queues every chunk covering {@code positions} for a resend. The relight and sendChunk happen once per tick in
     * {@link ChunkResends}, which de-duplicates and rate-limits; sending directly flooded the client's chunk queue and
     * left stale chunks.
     */
    private static void resendChunks(Instance instance, Collection<BlockVec> positions) {
        for (BlockVec pos : positions) {
            ChunkResends.markBlock(instance, pos.blockX(), pos.blockZ());
        }
    }

    /** The whole-block position a point sits in (avoids the deprecated {@code BlockVec(Point)}). */
    static BlockVec blockOf(net.minestom.server.coordinate.Point point) {
        return new BlockVec(point.blockX(), point.blockY(), point.blockZ());
    }
}
