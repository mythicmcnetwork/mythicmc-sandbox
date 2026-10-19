package com.mythicmc.sandboxmc.build.patterns.impl;

import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.PatternType;
import com.mythicmc.sandboxmc.build.support.io.MinecraftCodec;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.Instance;

import java.io.IOException;

public class PassthroughPattern extends CreativePattern {
    public PassthroughPattern() {
        super(PatternType.PASSTHROUGH);
    }

    @Override
    public String labelMM() {
        return Strings.text("build.patterns.impl.passthrough-pattern.label");
    }

    @Override
    public Lore lore() {
        return new Lore().add(Strings.text("build.patterns.impl.passthrough-pattern.lore"));
    }

    @Override
    public CreativePattern compute(Instance instance, Point blockPos) {
        return new SingleBlockPattern(instance.getBlock(blockPos));
    }

    @Override
    public CreativePattern copy() {
        return new PassthroughPattern();
    }

    @Override
    public boolean canBePickedUp() {
        return true;
    }

    public static final Codec CODEC = new Codec();
    public static class Codec implements MinecraftCodec<PassthroughPattern> {
        @Override
        public void encode(PassthroughPattern obj, MinecraftOutputStream out) throws IOException {
        }

        @Override
        public PassthroughPattern decode(MinecraftInputStream in) throws IOException {
            return new PassthroughPattern();
        }
    }
}
