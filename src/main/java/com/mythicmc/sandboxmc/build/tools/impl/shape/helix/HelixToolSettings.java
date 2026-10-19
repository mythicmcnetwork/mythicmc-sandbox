package com.mythicmc.sandboxmc.build.tools.impl.shape.helix;

import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.tools.data.ItemBoundPattern;
import com.mythicmc.sandboxmc.build.tools.impl.shape.helix.work.HelixGenSettings;
import com.mythicmc.sandboxmc.build.tools.impl.shape.rotation.ShapeRotation;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.block.Block;

public class HelixToolSettings implements ItemBoundPattern {
    private int radius = HelixTool.DEFAULT_RADIUS;
    private int stretch = HelixTool.DEFAULT_STRETCH;
    private int height = HelixTool.DEFAULT_HEIGHT;
    private int thickness = HelixTool.DEFAULT_THICKNESS;
    private ShapeRotation rotationMode = ShapeRotation.NONE;
    private int customAngle = 0;
    private byte[] pattern;

    public int getRadius() {
        return radius;
    }

    public void setRadius(int radius) {
        this.radius = radius;
    }

    public int getStretch() {
        return stretch;
    }

    public void setStretch(int stretch) {
        this.stretch = stretch;
    }

    public int getHeight() {
        return height;
    }

    public void setHeight(int height) {
        this.height = height;
    }

    public int getThickness() {
        return thickness;
    }

    public void setThickness(int thickness) {
        this.thickness = thickness;
    }

    public ShapeRotation getRotationMode() {
        return rotationMode;
    }

    public void setRotationMode(ShapeRotation rotationMode) {
        this.rotationMode = rotationMode;
    }

    public int getCustomAngle() {
        return customAngle;
    }

    public void setCustomAngle(int customAngle) {
        this.customAngle = ((customAngle % 360) + 360) % 360;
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

    public HelixGenSettings createGenSettings(BlockVec targetPos, MaskLookup mask, Vec axis) {
        return new HelixGenSettings(targetPos, radius, stretch, height, thickness, axis, getPattern(), mask);
    }
}
