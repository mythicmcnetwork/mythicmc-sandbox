package com.mythicmc.sandboxmc.build.patterns.impl;

import com.mythicmc.sandboxmc.build.blockvolume.palette.DumbPalette;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.PatternType;
import com.mythicmc.sandboxmc.build.patterns.legacy.LegacySingleBlockPatternCodec;
import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.build.support.io.MinecraftCodec;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.TinkeredBlock;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;
import net.minestom.server.item.Material;

import java.io.IOException;

public class SingleBlockPattern extends CreativePattern {
    private final Block block;

    public SingleBlockPattern(Block block) {
        super(PatternType.SINGLE_BLOCK);
        this.block = block;
    }

    public Block getBlock() {
        return block;
    }

    @Override
    public String labelMM() {
        return TinkeredBlock.getNameMM(block);
    }

    @Override
    public Lore lore() {
        return new Lore().add(labelMM());
    }

    @Override
    public ItemBuilder2 icon() {
        Material mat = block.registry().material();
        if (block == Block.AIR) {
            mat = Material.MILK_BUCKET;
        }
        mat = mat == null ? Material.BEDROCK : mat;
        return new ItemBuilder2(mat);
    }

    @Override
    public String getTypeName() {
        if (TinkeredBlock.is(block)) {
            return Strings.text("build.patterns.impl.single-block-pattern.tinkered-type-name");
        }
        return super.getTypeName();
    }

    @Override
    public CreativePattern compute(Instance instance, Point blockPos) {
        return this;
    }

    @Override
    public CreativePattern copy() {
        return new SingleBlockPattern(block);
    }

    @Override
    public boolean canBePickedUp() {
        return true;
    }

    public static final Codec CODEC = new Codec();
    public static final MinecraftCodec<SingleBlockPattern> OLD_CODEC = LegacySingleBlockPatternCodec.INSTANCE;
    public static class Codec implements MinecraftCodec<SingleBlockPattern> {
        @Override
        public void encode(SingleBlockPattern pattern, MinecraftOutputStream out) throws IOException {
            DumbPalette.BLOCK_CODEC_FULL.encode(pattern.getBlock(), out);
        }

        @Override
        public SingleBlockPattern decode(MinecraftInputStream in) throws IOException {
            return new SingleBlockPattern(DumbPalette.BLOCK_CODEC_FULL.decode(in));
        }
    }
}
