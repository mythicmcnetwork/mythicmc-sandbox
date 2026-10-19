package com.mythicmc.sandboxmc.build.tools.impl.shape.spike;

import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import com.mythicmc.sandboxmc.build.tools.data.ItemBoundPattern;
import com.mythicmc.sandboxmc.build.tools.impl.shape.rotation.ShapeRotation;
import com.mythicmc.sandboxmc.build.tools.impl.shape.spike.work.SpikeGenSettings;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.block.Block;

public class SpikeToolSettings implements ItemBoundPattern {
    private int radius = (int) SpikeGenSettings.DEFAULT_RADIUS;
    private int height = (int) SpikeGenSettings.DEFAULT_HEIGHT;
    private int chunkiness = (int) SpikeGenSettings.DEFAULT_CHUNKINESS;
    private byte[] pattern;
    private boolean hollow = false;
    private boolean centered = true;
    private ShapeRotation rotationMode = ShapeRotation.NONE;
    private int customAngle = 0;

    public double getRadius() {
        return radius;
    }

    public void setRadius(int radius) {
        this.radius = radius;
    }

    public double getHeight() {
        return height;
    }

    public void setHeight(int height) {
        this.height = height;
    }

    public double getChunkiness() {
        return chunkiness;
    }

    public void setChunkiness(int chunkiness) {
        this.chunkiness = chunkiness;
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

    public boolean isEven() {
        return !centered;
    }

    public void setCentered(boolean centered) {
        this.centered = centered;
    }

    public boolean isCentered() {
        return centered;
    }

    public ShapeRotation getRotationMode() {
        return rotationMode;
    }

    public void setRotationMode(ShapeRotation rotationMode) {
        this.rotationMode = rotationMode;
    }

    public double getCustomAngle() {
        return customAngle;
    }

    public void setCustomAngle(int customAngle) {
        this.customAngle = ((customAngle % 360) + 360) % 360;
    }

    public SpikeGenSettings createGenSettings(BlockVec targetPos, MaskLookup mask, Vec direction) {
        return new SpikeGenSettings(
                targetPos,
                getPattern(),
                mask,
                radius,
                height,
                chunkiness,
                hollow,
                centered,
                direction
        );
    }
}
