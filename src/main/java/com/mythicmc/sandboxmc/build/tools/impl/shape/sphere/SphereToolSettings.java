package com.mythicmc.sandboxmc.build.tools.impl.shape.sphere;

import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import com.mythicmc.sandboxmc.build.masks.lookup.MaskLookup;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.tools.data.ItemBoundPattern;
import com.mythicmc.sandboxmc.build.tools.impl.shape.sphere.snipe.SphereSnipeSettings;
import com.mythicmc.sandboxmc.build.tools.impl.shape.sphere.work.SphereGenSettings;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.instance.block.Block;

public class SphereToolSettings implements ItemBoundPattern, SphereSnipeSettings {
    private int radius = SphereTool.DEFAULT_RADIUS;
    private byte[] pattern;
    private boolean hollow = false;
    private boolean centered = true;

    @Override
    public double getRadius() {
        return radius;
    }

    public void setRadius(int radius) {
        this.radius = radius;
    }

    public boolean hasPattern() {
        return pattern != null;
    }

    public CreativePattern getPattern() {
        if (pattern == null) return new SingleBlockPattern(Block.STONE);
        return MinecraftInputStream.fromBytesSneaky(pattern, CreativePattern.CODEC);
    }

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

    public SphereGenSettings createGenSettings(BlockVec targetPos, MaskLookup mask) {
        return new SphereGenSettings(
                targetPos,
                radius,
                getPattern(),
                hollow,
                centered,
                mask
        );
    }
}
