package com.mythicmc.sandboxmc.block.redstone;

import com.mythicmc.sandboxmc.bounds.BoundedInstanceContainer;
import com.mythicmc.sandboxmc.house.GameRule;
import com.mythicmc.sandboxmc.house.House;
import com.mythicmc.sandboxmc.house.HouseManager;
import com.mythicmc.sandboxmc.permission.Access;
import com.mythicmc.sandboxmc.permission.Capability;
import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.PlayerHand;
import net.minestom.server.event.Event;
import net.minestom.server.event.EventNode;
import net.minestom.server.event.instance.InstanceBlockUpdateEvent;
import net.minestom.server.event.instance.InstanceChunkLoadEvent;
import net.minestom.server.event.instance.InstanceChunkUnloadEvent;
import net.minestom.server.event.instance.InstanceTickEvent;
import net.minestom.server.event.player.PlayerBlockInteractEvent;
import net.minestom.server.instance.Chunk;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.Section;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.palette.Palette;
import net.minestom.server.tag.Tag;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.function.Function;

/**
 * Wires {@link PlotRedstone} to the server: one per instance, made the first time a redstone block shows up,
 * rebuilt from a palette scan as chunks load. Circuits run only in a sandbox whose owner left the Redstone and
 * Block Updates gamerules on, and pause while nobody is inside.
 */
public final class Redstone {
    static final Tag<PlotRedstone> PLOT = Tag.Transient("sandbox:redstone");

    private Redstone() {}

    /** After VisitGuard, so a refused click arrives cancelled. */
    public static void register(HouseManager houses) {
        MinecraftServer.getGlobalEventHandler().addChild(node(instance -> {
            House house = houses.byInstance(instance);
            return new PlotRedstone(instance, house, () -> !instance.getPlayers().isEmpty(),
                    () -> house != null && running(house));
        }));
    }

    static boolean running(House house) {
        boolean frozen = house.instance() instanceof BoundedInstanceContainer bounded && !bounded.isBlockUpdatesEnabled();
        return !frozen && house.gameRules().enabled(GameRule.REDSTONE);
    }

    static EventNode<Event> node(Function<Instance, PlotRedstone> factory) {
        return EventNode.all("redstone")
                .addListener(InstanceBlockUpdateEvent.class, event -> {
                    PlotRedstone plot = plot(event.getInstance(), factory, PowerNet.interesting(event.getBlock()));
                    if (plot != null) plot.changed(event.getBlockPosition());
                })
                .addListener(InstanceChunkLoadEvent.class, event -> {
                    List<BlockVec> found = scan(event.getChunk());
                    PlotRedstone plot = plot(event.getInstance(), factory, !found.isEmpty());
                    if (plot != null) found.forEach(plot::changed);
                })
                .addListener(InstanceChunkUnloadEvent.class, event -> {
                    PlotRedstone plot = event.getInstance().getTag(PLOT);
                    if (plot != null) plot.unloaded(event.getChunkX(), event.getChunkZ());
                })
                .addListener(PlayerBlockInteractEvent.class, event -> {
                    if (event.isCancelled() || event.getHand() != PlayerHand.MAIN) return;
                    Player player = event.getPlayer();
                    if (player.isSneaking() && (!player.getItemInMainHand().isAir() || !player.getItemInOffHand().isAir())) return;
                    Block block = event.getBlock();
                    if (!PlotRedstone.clickable(block)) return;
                    // Changing a repeater's delay edits the build; pressing and pulling only use it.
                    if (block.compare(Block.REPEATER) && !Access.can(player, Capability.BUILD)) return;
                    event.setBlockingItemUse(true);
                    PlotRedstone plot = plot(event.getInstance(), factory, true);
                    if (plot != null) plot.click(player, event.getBlockPosition(), block);
                })
                .addListener(InstanceTickEvent.class, event -> {
                    PlotRedstone plot = event.getInstance().getTag(PLOT);
                    if (plot != null) plot.tick();
                });
    }

    private static PlotRedstone plot(Instance instance, Function<Instance, PlotRedstone> factory, boolean create) {
        if (!create) return instance.getTag(PLOT);
        return instance.updateAndGetTag(PLOT, existing -> existing != null ? existing : factory.apply(instance));
    }

    /** Every redstone block in a freshly loaded chunk. Scan only: the plot queues them for its tick. */
    static List<BlockVec> scan(Chunk chunk) {
        BitSet states = PowerNet.interestingStates();
        List<BlockVec> found = new ArrayList<>();
        int baseX = chunk.getChunkX() * Chunk.CHUNK_SIZE_X;
        int baseZ = chunk.getChunkZ() * Chunk.CHUNK_SIZE_Z;
        chunk.lockReadLock();
        try {
            int section = chunk.getMinSection();
            for (Section s : chunk.getSections()) {
                Palette palette = s.blockPalette();
                int baseY = section * Chunk.CHUNK_SECTION_SIZE;
                if (palette.count() > 0) {
                    palette.getAllPresent((x, y, z, stateId) -> {
                        if (states.get(stateId)) found.add(new BlockVec(baseX + x, baseY + y, baseZ + z));
                    });
                }
                section++;
            }
        } finally {
            chunk.unlockReadLock();
        }
        return found;
    }
}
