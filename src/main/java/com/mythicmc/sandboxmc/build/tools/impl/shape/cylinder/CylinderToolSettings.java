package com.mythicmc.sandboxmc.build.tools.impl.shape.cylinder;

import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.tools.data.ItemBoundPattern;
import com.mythicmc.sandboxmc.build.tools.impl.shape.cylinder.work.CylinderGenSettings;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.instance.block.Block;

public class CylinderToolSettings implements ItemBoundPattern {
    private byte[] pattern;
    private double radius = CylinderGenSettings.DEFAULT_RADIUS;
    private double thickness = CylinderGenSettings.DEFAULT_THICKNESS;
    private boolean hollow = false;
    private boolean even = false;

    @Override
    public CreativePattern getPattern() {
        if (pattern == null) return new SingleBlockPattern(Block.STONE);
        return MinecraftInputStream.fromBytesSneaky(pattern, CreativePattern.CODEC);
    }

    @Override
    public boolean hasPattern() {
        return pattern != null;
    }

    @Override
    public void setPattern(CreativePattern pattern) {
        this.pattern = MinecraftOutputStream.toBytesSneaky(pattern, CreativePattern.CODEC);
    }

    public double getRadius() {
        return radius;
    }

    public void setRadius(double radius) {
        this.radius = radius;
    }

    public double getThickness() {
        return thickness;
    }

    public void setThickness(double thickness) {
        this.thickness = thickness;
    }

    public boolean isHollow() {
        return hollow;
    }

    public void setHollow(boolean hollow) {
        this.hollow = hollow;
    }

    public boolean isEven() {
        return even;
    }

    public void setEven(boolean even) {
        this.even = even;
    }

    public CylinderGenSettings createGenSettings(BlockVec target, MaskLookup mask) {
        return new CylinderGenSettings(
                target,
                getPattern(),
                mask,
                radius,
                thickness,
                hollow,
                !even
        );
    }
}
