package com.mythicmc.sandboxmc.build.patterns;

import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.build.support.io.MinecraftCodec;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;

import java.io.IOException;

public abstract class CreativePattern {
    public static final int MAX_RECURSION = 5;

    private final PatternType type;

    protected CreativePattern(PatternType type) {
        this.type = type;
    }

    public abstract String labelMM();

    public String describeMM() {
        return this instanceof SingleBlockPattern
                ? labelMM()
                : getTypeName() + " " + labelMM();
    }

    public abstract Lore lore();

    public ItemBuilder2 icon() {
        return type.icon();
    }

    public String getTypeName() {
        return getType().getName();
    }

    public final boolean hasEditMenu() {
        return type.hasEditMenu();
    }

    public final Block computeBlock(Instance instance, Point blockPos) {
        return computeBlock(instance, blockPos, PatternContext.NONE);
    }

    public final Block computeBlock(Instance instance, Point blockPos, PatternContext context) {
        CreativePattern pattern = compute(instance, blockPos, context);
        int recursions = 1;
        while (recursions < MAX_RECURSION) {
            if (pattern instanceof SingleBlockPattern single) {
                return single.getBlock();
            }
            pattern = pattern.compute(instance, blockPos, context);
            ++recursions;
        }
        throw new IllegalStateException("Too much recursion in pattern compute");
    }

    public abstract CreativePattern compute(Instance instance, Point blockPos);

    public CreativePattern compute(Instance instance, Point blockPos, PatternContext context) {
        return compute(instance, blockPos);
    }

    public abstract CreativePattern copy();

    public final PatternType getType() {
        return type;
    }

    public abstract boolean canBePickedUp();

    public static final Codec CODEC = new Codec();
    public static class Codec implements MinecraftCodec<CreativePattern> {
        @Override
        public void encode(CreativePattern pattern, MinecraftOutputStream out) throws IOException {
            PatternType type = pattern.type;
            out.writeVarInt(type.getDbKey());
            MinecraftCodec codec = type.getCodec();
            codec.encode(pattern, out);
        }

        @Override
        public CreativePattern decode(MinecraftInputStream in) throws IOException {
            int typeId = in.readVarInt();
            PatternType patternType = PatternType.BY_DB_KEY.get(typeId);
            if (patternType == null) {
                throw new IOException("Unknown pattern type for id " + typeId);
            }
            return patternType.getCodec().decode(in);
        }
    }
}
