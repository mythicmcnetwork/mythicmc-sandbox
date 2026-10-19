package com.mythicmc.sandboxmc.build.tools.impl.shape.walls;

import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.tools.data.ItemBoundPattern;
import com.mythicmc.sandboxmc.build.tools.impl.shape.walls.work.WallsGenSettings;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Point;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.block.Block;

public class WallsToolSettings implements ItemBoundPattern {
    private int width = 7;
    private int height = 5;
    private int depth = 7;

    private byte[] pattern;

    private boolean floor;
    private boolean roof;

    public int getWidth() {
        return width;
    }

    public void setWidth(int width) {
        this.width = width;
    }

    public int getHeight() {
        return height;
    }

    public void setHeight(int height) {
        this.height = height;
    }

    public int getDepth() {
        return depth;
    }

    public void setDepth(int depth) {
        this.depth = depth;
    }

    public Vec getDimensions() {
        return new Vec(width, height, depth);
    }

    @Override
    public boolean hasPattern() {
        return pattern != null;
    }

    @Override
    public CreativePattern getPattern() {
        if (pattern == null) return new SingleBlockPattern(Block.STONE_BRICKS);
        return MinecraftInputStream.fromBytesSneaky(pattern, CreativePattern.CODEC);
    }

    @Override
    public void setPattern(CreativePattern pattern) {
        this.pattern = MinecraftOutputStream.toBytesSneaky(pattern, CreativePattern.CODEC);
    }

    public boolean isFloor() {
        return floor;
    }

    public void setFloor(boolean floor) {
        this.floor = floor;
    }

    public boolean isRoof() {
        return roof;
    }

    public void setRoof(boolean roof) {
        this.roof = roof;
    }

    public WallsGenSettings createGenSettings(BlockVec target, MaskLookup mask) {
        Vec dimensions = new Vec(width, height, depth);
        // Centre the footprint on the target horizontally; sit the walls on the target's Y (base up),
        // so a click at floor level raises the walls out of the ground rather than burying half of them.
        Vec offset = new Vec(Math.floor(width / 2.0), 0, Math.floor(depth / 2.0));
        Point bbStart = target.sub(offset);
        BoundingBox bb = new BoundingBox(width, height, depth, bbStart);
        return new WallsGenSettings(bb, getPattern(), mask, floor, roof);
    }
}
