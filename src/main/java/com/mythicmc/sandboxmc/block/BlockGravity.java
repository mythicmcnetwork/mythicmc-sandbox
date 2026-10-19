package com.mythicmc.sandboxmc.block;

import com.mythicmc.sandboxmc.SandboxServices;
import com.mythicmc.sandboxmc.bounds.BoundedInstanceContainer;
import com.mythicmc.sandboxmc.plot.Plots;
import net.kyori.adventure.sound.Sound;
import net.minestom.server.MinecraftServer;
import net.minestom.server.collision.Aerodynamics;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.metadata.other.FallingBlockMeta;
import net.minestom.server.event.EventFilter;
import net.minestom.server.event.EventNode;
import net.minestom.server.event.instance.InstanceBlockUpdateEvent;
import net.minestom.server.event.trait.InstanceEvent;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.sound.SoundEvent;
import net.minestom.server.tag.Tag;
import net.minestom.server.timer.TaskSchedule;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Sand, gravel, concrete powder, anvils and dragon eggs fall, ported from Arcade. Frozen by the Block Updates gamerule,
 * capped per plot, and a block that cannot land is lost rather than dropped (the sandbox never drops items).
 */
public final class BlockGravity {
    static final int MAX_FALLING_PER_PLOT = 256;
    private static final Tag<Set<BlockVec>> PENDING = Tag.Transient("sandbox:gravity-pending");
    static final Tag<AtomicInteger> FALLING = Tag.Transient("sandbox:gravity-falling");

    private BlockGravity() { }

    public static void register() {
        MinecraftServer.getGlobalEventHandler().addChild(node());
    }

    static EventNode<InstanceEvent> node() {
        return EventNode.type("block-gravity", EventFilter.INSTANCE,
                (event, instance) -> !(instance instanceof BoundedInstanceContainer bounded)
                        || bounded.isBlockUpdatesEnabled())
                .addListener(InstanceBlockUpdateEvent.class, event -> {
                    checkSoon(event.getInstance(), event.getBlockPosition());
                    checkSoon(event.getInstance(), event.getBlockPosition().add(0, 1, 0));
                });
    }

    static int falling(Instance world) {
        AtomicInteger count = world.getTag(FALLING);
        return count == null ? 0 : count.get();
    }

    private static boolean anvil(Block block) {
        return block.compare(Block.ANVIL) || block.compare(Block.CHIPPED_ANVIL) || block.compare(Block.DAMAGED_ANVIL);
    }

    private static boolean falls(Block block) {
        return anvil(block) || block.compare(Block.SAND) || block.compare(Block.RED_SAND)
                || block.compare(Block.GRAVEL) || block.compare(Block.DRAGON_EGG)
                || fragile(block) || block.key().value().endsWith("_concrete_powder");
    }

    private static boolean fragile(Block block) {
        return block.compare(Block.SUSPICIOUS_SAND) || block.compare(Block.SUSPICIOUS_GRAVEL);
    }

    private static boolean free(Block block) {
        return block.air() || block.liquid() || block.replaceable()
                || block.compare(Block.FIRE) || block.compare(Block.SOUL_FIRE);
    }

    private static void checkSoon(Instance world, BlockVec position) {
        var dimension = world.getCachedDimensionType();
        if (position.y() < dimension.minY() || position.y() >= dimension.maxY()) return;
        if (!world.isChunkLoaded(position) || !falls(world.getBlock(position))) return;
        Set<BlockVec> pending = world.updateAndGetTag(PENDING,
                existing -> existing == null ? ConcurrentHashMap.newKeySet() : existing);
        if (!pending.add(position)) return;
        int delay = world.getBlock(position).compare(Block.DRAGON_EGG) ? 5 : 2;
        world.scheduler().buildTask(() -> {
            pending.remove(position);
            if (!world.isChunkLoaded(position)) return;
            if (world instanceof BoundedInstanceContainer bounded && !bounded.isBlockUpdatesEnabled()) return;
            Block block = world.getBlock(position);
            if (!falls(block) || (position.y() > dimension.minY()
                    && !free(world.getBlock(position.sub(0, 1, 0))))) return;
            AtomicInteger count = world.updateAndGetTag(FALLING,
                    existing -> existing == null ? new AtomicInteger() : existing);
            // Over the cap the block stays floating; its next neighbour update tries again.
            if (count.incrementAndGet() > MAX_FALLING_PER_PLOT) {
                count.decrementAndGet();
                return;
            }
            if (!place(world, position, Block.AIR)) {
                count.decrementAndGet();
                return;
            }
            Plots.spawnFrom(world, new FallingBlock(block, position, count),
                    new Pos(position.x() + .5, position.y() + .01, position.z() + .5));
        }).delay(TaskSchedule.tick(delay)).schedule();
    }

    /** In a shared world the change goes through its diff store so it persists; false inside a protected structure. */
    private static boolean place(Instance world, BlockVec at, Block block) {
        var store = SandboxServices.worlds();
        var shared = store == null ? null : store.byInstance(world);
        if (shared != null) {
            return shared.applyEdit(null, at.blockX(), at.blockY(), at.blockZ(), block);
        }
        world.setBlock(at, block);
        return true;
    }

    static final class FallingBlock extends Entity {
        private final Block block;
        private final AtomicInteger count;

        private FallingBlock(Block block, BlockVec origin, AtomicInteger count) {
            super(EntityType.FALLING_BLOCK);
            this.block = block;
            this.count = count;
            setAerodynamics(new Aerodynamics(.04, .98, .98));
            setBoundingBox(.98, .98, .98);
            preventBlockPlacement = false;
            var meta = (FallingBlockMeta) getEntityMeta();
            meta.setBlock(block);
            meta.setSpawnPosition(origin);
        }

        @Override
        public void update(long time) {
            if (position.y() < instance.getCachedDimensionType().minY() - 64 || getAliveTicks() > 600) {
                remove();
                return;
            }
            if (!onGround) return;
            BlockVec landing = position.add(0, 1e-6, 0).asBlockVec();
            if (!fragile(block) && free(instance.getBlock(landing)) && !free(instance.getBlock(landing.sub(0, 1, 0)))
                    && place(instance, landing, block)) {
                // Keeps the exact state, including anvil facing and damage.
                if (anvil(block)) sound(SoundEvent.BLOCK_ANVIL_LAND);
            } else {
                sound(block.registry().getBlockSoundType().breakSound());
            }
            remove();
        }

        @Override
        protected void remove(boolean permanent) {
            if (!isRemoved()) count.decrementAndGet();
            super.remove(permanent);
        }

        private void sound(SoundEvent event) {
            getViewersAsAudience().playSound(Sound.sound(event, Sound.Source.BLOCK, 1, 1),
                    position.x(), position.y(), position.z());
        }
    }
}
