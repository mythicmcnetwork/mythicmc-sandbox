package com.mythicmc.sandboxmc.build.blockvolume;

import com.mythicmc.sandboxmc.build.support.ChunkReads;
import com.mythicmc.sandboxmc.build.support.BoundingBoxUtils;
import com.mythicmc.sandboxmc.build.blockvolume.impl.BlockArray;
import com.mythicmc.sandboxmc.build.blockvolume.impl.BlockEmpty;
import com.mythicmc.sandboxmc.build.blockvolume.impl.BlockMap;
import com.mythicmc.sandboxmc.build.blockvolume.impl.BlockUniform;
import com.mythicmc.sandboxmc.build.blockvolume.palette.DumbPalette;
import com.mythicmc.sandboxmc.build.blockvolume.util.RelativePos;
import com.mythicmc.sandboxmc.build.blockvolume.util.VolumeBlockEntity;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.instance.block.BlockHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnknownNullability;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

public class BlockVolumeBuilder {
    private static final Logger LOG = LoggerFactory.getLogger(BlockVolumeBuilder.class);

    // Approximate per-cell cost of each representation, matching sizeInBytes. Used to pick the cheaper.
    private static final long BLOCK_REF_BYTES = 4;
    private static final long MAP_ENTRY_BYTES = 96;

    private static int capacityFor(int size) {
        return Math.max(16, (int) (size / 0.75f) + 1);
    }

    private final Set<Block> types = new HashSet<>();
    private final Object2ObjectOpenHashMap<BlockVec, Block> data = new Object2ObjectOpenHashMap<>();
    private final Map<BlockVec, VolumeBlockEntity> blockEntities = new HashMap<>();

    private Vec min = new Vec(Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE);
    private Vec max = new Vec(Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE);

    public BlockVolumeBuilder set(Point pointInWorld, Instance instance) {
        Block block = ChunkReads.block(instance, pointInWorld);
        return set(pointInWorld.blockX(), pointInWorld.blockY(), pointInWorld.blockZ(), block);
    }

    public BlockVolumeBuilder set(int worldX, int worldY, int worldZ, Instance instance) {
        return set(worldX, worldY, worldZ, ChunkReads.block(instance, worldX, worldY, worldZ));
    }

    public BlockVolumeBuilder set(Point pointInWorld, Block block) {
        return set(pointInWorld.blockX(), pointInWorld.blockY(), pointInWorld.blockZ(), block);
    }

    public BlockVolumeBuilder set(int worldX, int worldY, int worldZ, Block block) {
        types.add(block);
        BlockVec blockVec = new BlockVec(worldX, worldY, worldZ);
        data.put(blockVec, block);

        min = min.min(blockVec);
        max = max.max(blockVec);

        BlockHandler handler = block.handler();
        if (handler != null) {
            VolumeBlockEntity blockEntity = VolumeBlockEntity.fromBlock(block, handler);
            blockEntities.put(blockVec, blockEntity);
        }

        return this;
    }

    @Nullable
    public Block get(Point blockPos) {
        return get(blockPos.blockX(), blockPos.blockY(), blockPos.blockZ());
    }

    @Nullable
    public Block get(int worldX, int worldY, int worldZ) {
        BlockVec blockVec = new BlockVec(worldX, worldY, worldZ);
        return data.get(blockVec);
    }

    public Block.Getter getter(Instance instance) {
        return new Block.Getter() {
            @Override
            public @UnknownNullability Block getBlock(int x, int y, int z, @NotNull Block.Getter.Condition condition) {
                Block block = get(x, y, z);
                return block == null
                        ? ChunkReads.block(instance, x, y, z)
                        : block;
            }
        };
    }

    public int countBlocks() {
        return data.size();
    }

    public boolean isEmpty() {
        return countBlocks() == 0;
    }

    public BoundingBox getCuboid() {
        return BoundingBox.fromPoints(min, max.add(1, 1, 1));
    }

    public BlockVolume build() {
        if (data.isEmpty()) {
            return new BlockEmpty();
        }

        BoundingBox boundingBox = BoundingBox.fromPoints(min, max.add(1, 1, 1));
        double width = boundingBox.width();
        double height = boundingBox.height();
        double depth = boundingBox.depth();

        DumbPalette palette = new DumbPalette(types);

        long volume = BoundingBoxUtils.volumeRounded(boundingBox);

        if (types.size() == 1 && blockEntities.isEmpty() && data.size() == volume) {
            BlockVec position = min.asBlockVec();
            BlockVec dimensions = new BlockVec(width, height, depth);
            Block block = types.iterator().next();
            return new BlockUniform(position, dimensions, block);
        }

        // The map only wins below BLOCK_REF_BYTES / MAP_ENTRY_BYTES coverage (about 4%).
        boolean sparseIsCheaper = data.size() * MAP_ENTRY_BYTES < volume * BLOCK_REF_BYTES;
        if (sparseIsCheaper) {
            BlockVec position = min.asBlockVec();
            Map<RelativePos, Block> rel = new HashMap<>(capacityFor(data.size()));
            data.forEach((blockVec, block) -> {
                RelativePos relPos = RelativePos.to(position, blockVec);
                rel.put(relPos, block);
            });

            Map<RelativePos, VolumeBlockEntity> relEntities = new HashMap<>(capacityFor(blockEntities.size()));
            blockEntities.forEach((blockVec, blockEntity) -> {
                RelativePos relPos = RelativePos.to(position, blockVec);
                relEntities.put(relPos, blockEntity);
            });

            BlockVec dimensions = new BlockVec(width, height, depth);
            return new BlockMap(position, dimensions, palette, rel, relEntities);
        } else {
            BlockVec position = min.asBlockVec();
            BlockVec dimensions = new BlockVec(width, height, depth);

            Block[] dataYZX = new Block[(int) volume];
            AtomicInteger nonNull = new AtomicInteger();
            data.forEach((blockVec, block) -> {
                RelativePos relPos = RelativePos.to(position, blockVec);
                try {
                    int index = BlockArray.computeIndexYZX(dimensions, relPos.dx(), relPos.dy(), relPos.dz());
                    dataYZX[index] = block;
                    nonNull.incrementAndGet();
                } catch (Throwable t) {
                    throw new RuntimeException("Error at " + relPos + ", dim " + dimensions, t);
                }
            });

            Map<RelativePos, VolumeBlockEntity> relEntities = new HashMap<>();
            blockEntities.forEach((blockVec, blockEntity) -> {
                RelativePos relPos = RelativePos.to(position, blockVec);
                relEntities.put(relPos, blockEntity);
            });

            return new BlockArray(position, dimensions, palette, dataYZX, nonNull.get(), relEntities);
        }
    }
}
