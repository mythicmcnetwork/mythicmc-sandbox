package com.mythicmc.sandboxmc.build.tools.impl.shape.torus;

import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.tools.data.ItemBoundPattern;
import com.mythicmc.sandboxmc.build.tools.impl.shape.torus.work.TorusGenSettings;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.instance.block.Block;

public class TorusToolSettings implements ItemBoundPattern {
    private int radius = TorusTool.DEFAULT_RADIUS;
    private int tube = TorusTool.DEFAULT_TUBE;
    private byte[] pattern;
    private boolean hollow = false;

    public double getRadius() {
        return radius;
    }

    public void setRadius(int radius) {
        this.radius = radius;
    }

    public double getTube() {
        return tube;
    }

    public void setTube(int tube) {
        this.tube = tube;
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

    public TorusGenSettings createGenSettings(BlockVec targetPos, MaskLookup mask) {
        return new TorusGenSettings(targetPos, radius, tube, getPattern(), hollow, mask);
    }
}
