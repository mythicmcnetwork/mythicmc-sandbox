package com.mythicmc.sandboxmc.build.tools.impl.shape.disc;

import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.tools.data.ItemBoundPattern;
import com.mythicmc.sandboxmc.build.tools.impl.shape.disc.work.DiscGenSettings;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.instance.block.Block;

public class DiscToolSettings implements ItemBoundPattern {
    private int radius = DiscTool.DEFAULT_RADIUS;
    private byte[] pattern;
    private boolean hollow = false;

    public double getRadius() {
        return radius;
    }

    public void setRadius(int radius) {
        this.radius = radius;
    }

    @Override
    public boolean hasPattern() {
        return pattern != null;
    }

    @Override
    public CreativePattern getPattern() {
        if (pattern == null) return new SingleBlockPattern(Block.STONE);
        return MinecraftInputStream.fromBytesSneaky(pattern, CreativePattern.CODEC);
    }

    @Override
    public void setPattern(CreativePattern pattern) {
        this.pattern = MinecraftOutputStream.toBytesSneaky(pattern, CreativePattern.CODEC);
    }

    public boolean isHollow() {
        return hollow;
    }

    public void setHollow(boolean hollow) {
        this.hollow = hollow;
    }

    public DiscGenSettings createGenSettings(BlockVec targetPos, MaskLookup mask) {
        return new DiscGenSettings(targetPos, radius, getPattern(), hollow, mask);
    }
}
