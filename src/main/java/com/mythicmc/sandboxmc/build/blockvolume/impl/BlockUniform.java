package com.mythicmc.sandboxmc.build.blockvolume.impl;

import com.mythicmc.sandboxmc.build.support.BoundingBoxUtils;
import com.mythicmc.sandboxmc.build.blockvolume.BlockVolume;
import com.mythicmc.sandboxmc.build.blockvolume.iterator.BlockConsumer;
import com.mythicmc.sandboxmc.build.blockvolume.iterator.VolumeIterator;
import com.mythicmc.sandboxmc.build.blockvolume.palette.DumbPalette;
import com.mythicmc.sandboxmc.build.blockvolume.util.RelativePos;
import com.mythicmc.sandboxmc.build.blockvolume.util.VolumeBlockEntity;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.instance.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Set;

public class BlockUniform implements BlockVolume {
    private final BlockVec position;
    private final BlockVec dimensions;
    private final Block block;

    public BlockUniform(BlockVec position, BlockVec dimensions, Block block) {
        this.position = position;
        this.dimensions = dimensions;
        this.block = block;
    }

    public BlockVec getPosition() {
        return position;
    }

    public BlockVec getDimensions() {
        return dimensions;
    }

    public Block getBlock() {
        return block;
    }

    public int getVolume() {
        return BoundingBoxUtils.blocksVolume(dimensions);
    }

    @Override
    public @Nullable Block getBlock(int x, int y, int z) {
        int dx = x - position.blockX();
        int dy = y - position.blockY();
        int dz = z - position.blockZ();
        // Match BlockArray.getBlock exactly, including its index based bounds check.
        int index = BlockArray.computeIndexYZX(dimensions, dx, dy, dz);
        if (index < 0 || index >= getVolume()) {
            return null;
        }
        return block;
    }

    @Override
    public VolumeIterator iterator() {
        return new UniformIterator();
    }

    @Override
    public int count() {
        return getVolume();
    }

    @Override
    public BoundingBox toCuboid() {
        return new BoundingBox(dimensions.blockX(), dimensions.blockY(), dimensions.blockZ(), position);
    }

    @Override
    public long sizeInBytes() {
        return 64L;
    }

    public BlockArray toBlockArray() {
        int volume = getVolume();
        Block[] dataYZX = new Block[volume];
        for (int i = 0; i < volume; ++i) {
            dataYZX[i] = block;
        }
        DumbPalette palette = new DumbPalette(Set.of(block));
        return new BlockArray(position, dimensions, palette, dataYZX, volume, Map.<RelativePos, VolumeBlockEntity>of());
    }

    public class UniformIterator implements VolumeIterator {
        private int index;

        @Override
        public boolean hasNext() {
            return index < getVolume();
        }

        @Override
        public void next(BlockConsumer consumer) {
            RelativePos rel = BlockArray.computeYZX(dimensions, index);
            int worldX = position.blockX() + rel.dx();
            int worldY = position.blockY() + rel.dy();
            int worldZ = position.blockZ() + rel.dz();
            consumer.consume(worldX, worldY, worldZ, block);
            ++index;
        }
    }
}
