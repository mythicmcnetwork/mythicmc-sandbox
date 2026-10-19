package com.mythicmc.sandboxmc.build.patterns.impl.gradient;

import com.mythicmc.sandboxmc.core.gui.support.ItemBuilder2;
import com.mythicmc.sandboxmc.core.gui.support.MiniText;
import com.mythicmc.sandboxmc.core.gui.util.Lore;
import com.mythicmc.sandboxmc.build.patterns.CreativePattern;
import com.mythicmc.sandboxmc.build.patterns.PatternContext;
import com.mythicmc.sandboxmc.build.patterns.PatternType;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.support.Axis;
import com.mythicmc.sandboxmc.build.support.io.MinecraftCodec;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import com.mythicmc.sandboxmc.build.tools.impl.tinker.TinkeredBlock;
import com.mythicmc.sandboxmc.text.Strings;
import net.minestom.server.coordinate.Point;
import net.minestom.server.instance.Instance;
import net.minestom.server.instance.block.Block;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * A fade between two blocks laid out along a chest row: the picked blocks at each end and the ones in
 * between filled in by {@link GradientPalette}. The steps are the whole model; the menu is that row.
 * Neighbouring steps are speckled by a hash of the block position, so the same edit paints the same way twice.
 */
public class GradientPattern extends CreativePattern {
    public static final int MAX_STEPS = 9;

    /** Two close colours pass through only one or two blocks, a flat wall, so the palette is made to find this many. */
    public static final int MIN_STEPS = 4;

    public static final int AUTO_BLOCKS = 0;

    private static final int DEFAULT_SPAN = 32;

    public static final int DEFAULT_DITHER = 100;
    public static final int MIN_DITHER = 0;
    public static final int MAX_DITHER = 100;

    private final int fromColor;
    private final int toColor;
    /**
     * The exact block a player put on each end, or null to show the closest match. Half the game is not
     * in the palette, so matching a picked block to its nearest neighbour returned a different block.
     */
    private final Block fromBlock;
    private final Block toBlock;
    private final Map<Integer, Block> pinned;

    private final Axis axis;
    private final boolean reversed;
    private final int dither;

    private final int blocks;

    private final int spanFrom;
    private final int spanTo;

    private final long seed;

    private List<Block> resolved;

    public GradientPattern(int fromColor, int toColor, Map<Integer, Block> pinned, Axis axis, boolean reversed,
                           int spanFrom, int spanTo, long seed) {
        this(fromColor, toColor, pinned, axis, reversed, DEFAULT_DITHER, spanFrom, spanTo, seed);
    }

    public GradientPattern(int fromColor, int toColor, Map<Integer, Block> pinned, Axis axis, boolean reversed,
                           int dither, int spanFrom, int spanTo, long seed) {
        this(fromColor, toColor, pinned, axis, reversed, dither, AUTO_BLOCKS, spanFrom, spanTo, seed);
    }

    public GradientPattern(int fromColor, int toColor, Map<Integer, Block> pinned, Axis axis, boolean reversed,
                           int dither, int blocks, int spanFrom, int spanTo, long seed) {
        this(fromColor, toColor, null, null, pinned, axis, reversed, dither, blocks, spanFrom, spanTo, seed);
    }

    public GradientPattern(int fromColor, int toColor, Block fromBlock, Block toBlock, Map<Integer, Block> pinned,
                           Axis axis, boolean reversed, int dither, int blocks, int spanFrom, int spanTo, long seed) {
        super(PatternType.GRADIENT);
        this.fromColor = fromColor & 0xFFFFFF;
        this.toColor = toColor & 0xFFFFFF;
        this.fromBlock = fromBlock;
        this.toBlock = toBlock;
        this.pinned = Map.copyOf(pinned);
        this.axis = axis;
        this.reversed = reversed;
        this.dither = Math.clamp(dither, MIN_DITHER, MAX_DITHER);
        this.blocks = blocks <= AUTO_BLOCKS ? AUTO_BLOCKS : Math.clamp(blocks, MIN_STEPS, MAX_STEPS);
        this.spanFrom = spanFrom;
        this.spanTo = spanTo;
        this.seed = seed;
    }

    public GradientPattern() {
        this(GradientPalette.packedRgb(Block.STONE), GradientPalette.packedRgb(Block.DEEPSLATE),
                Map.of(), Axis.Y, true, 0, DEFAULT_SPAN, ThreadLocalRandom.current().nextLong());
    }

    public int getFromColor() {
        return fromColor;
    }

    public GradientPattern withFromColor(int fromColor) {
        return new GradientPattern(fromColor, toColor, null, toBlock, pinned, axis, reversed, dither, blocks, spanFrom, spanTo, seed);
    }

    public int getToColor() {
        return toColor;
    }

    public GradientPattern withToColor(int toColor) {
        return new GradientPattern(fromColor, toColor, fromBlock, null, pinned, axis, reversed, dither, blocks, spanFrom, spanTo, seed);
    }

    public GradientPattern withFromBlock(Block block) {
        return new GradientPattern(GradientPalette.packedRgb(block), toColor, block, toBlock, pinned, axis, reversed,
                dither, blocks, spanFrom, spanTo, seed);
    }

    public GradientPattern withToBlock(Block block) {
        return new GradientPattern(fromColor, GradientPalette.packedRgb(block), fromBlock, block, pinned, axis, reversed,
                dither, blocks, spanFrom, spanTo, seed);
    }

    public Block getEndBlock(boolean start) {
        return start ? fromBlock : toBlock;
    }

    public Block getFrom() {
        return step(0);
    }

    public Block getTo() {
        return step(lastStep());
    }

    public boolean isPinned(int step) {
        return step > 0 && step < lastStep() && pinned.containsKey(step);
    }

    public GradientPattern withPinned(int step, Block block) {
        if (step <= 0) {
            return withFromBlock(block);
        }
        if (step >= lastStep()) {
            return withToBlock(block);
        }
        Map<Integer, Block> copy = new HashMap<>(pinned);
        copy.put(step, block);
        return new GradientPattern(fromColor, toColor, fromBlock, toBlock, copy, axis, reversed, dither, blocks, spanFrom, spanTo, seed);
    }

    public GradientPattern withUnpinned(int step) {
        if (!pinned.containsKey(step)) {
            return this;
        }
        Map<Integer, Block> copy = new HashMap<>(pinned);
        copy.remove(step);
        return new GradientPattern(fromColor, toColor, fromBlock, toBlock, copy, axis, reversed, dither, blocks, spanFrom, spanTo, seed);
    }

    public Axis getAxis() {
        return axis;
    }

    public boolean isReversed() {
        return reversed;
    }

    public GradientPattern withDirection(Axis axis, boolean reversed) {
        return new GradientPattern(fromColor, toColor, fromBlock, toBlock, pinned, axis, reversed, dither, blocks, spanFrom, spanTo, seed);
    }

    public int getDither() {
        return dither;
    }

    public GradientPattern withDither(int dither) {
        return new GradientPattern(fromColor, toColor, fromBlock, toBlock, pinned, axis, reversed, dither, blocks, spanFrom, spanTo, seed);
    }

    public int getBlocks() {
        return blocks;
    }

    public GradientPattern withBlocks(int blocks) {
        return new GradientPattern(fromColor, toColor, fromBlock, toBlock, pinned, axis, reversed, dither, blocks, spanFrom, spanTo, seed);
    }

    public boolean canAddBlock() {
        return stepCount() < MAX_STEPS;
    }

    public boolean canRemoveBlock() {
        return stepCount() > MIN_STEPS;
    }

    public GradientPattern withOneMoreBlock() {
        return withBlocks(stepCount() + 1);
    }

    public GradientPattern withOneFewerBlock() {
        return withBlocks(stepCount() - 1);
    }

    public int getSpanFrom() {
        return spanFrom;
    }

    public int getSpanTo() {
        return spanTo;
    }

    public GradientPattern withSpan(int from, int to) {
        return new GradientPattern(fromColor, toColor, fromBlock, toBlock, pinned, axis, reversed, dither, blocks, from, to, seed);
    }

    public List<Block> steps() {
        List<Block> cached = resolved;
        if (cached == null) {
            List<Block> ramp = blocks == AUTO_BLOCKS
                    ? GradientPalette.ramp(fromColor, toColor, MIN_STEPS, MAX_STEPS)
                    : GradientPalette.ramp(fromColor, toColor, blocks, blocks);
            if (ramp.isEmpty()) {
                ramp = List.of(Block.STONE);
            }

            List<Block> row = new ArrayList<>(ramp);
            for (int step = 1; step < row.size() - 1; ++step) {
                Block pinnedBlock = pinned.get(step);
                if (pinnedBlock != null) {
                    row.set(step, pinnedBlock);
                }
            }

            if (fromBlock != null) {
                row.set(0, fromBlock);
            }
            if (toBlock != null) {
                row.set(row.size() - 1, toBlock);
            }

            cached = List.copyOf(row);
            resolved = cached;
        }
        return cached;
    }

    public int stepCount() {
        return steps().size();
    }

    public int lastStep() {
        return stepCount() - 1;
    }

    public Block step(int index) {
        return steps().get(Math.clamp(index, 0, lastStep()));
    }

    public double progress(Point blockPos, PatternContext context) {
        double low;
        double high;
        if (context != null && context.hasRegion()) {
            low = axis.get(context.min());
            high = axis.get(context.max());
        } else {
            low = Math.min(spanFrom, spanTo);
            high = Math.max(spanFrom, spanTo);
        }

        double value = high <= low ? 0.0 : (axis.get(blockPos) - low) / (high - low);
        value = Math.clamp(value, 0.0, 1.0);
        return reversed ? 1.0 - value : value;
    }

    @Override
    public CreativePattern compute(Instance instance, Point blockPos) {
        return compute(instance, blockPos, PatternContext.NONE);
    }

    @Override
    public CreativePattern compute(Instance instance, Point blockPos, PatternContext context) {
        Mix mix = mixAt(progress(blockPos, context) * lastStep());
        boolean upper = noise(blockPos) < mix.upperShare();
        return new SingleBlockPattern(upper ? mix.upper() : mix.lower());
    }

    /**
     * The two blocks competing at a point on the row, and the share of the second. The blend runs between
     * {@link #anchors()}, not adjacent steps: stone to deepslate has nothing in between, so blending only
     * across the one boundary would give a solid half each with a speckled seam.
     */
    public Mix mixAt(double position) {
        List<Anchor> anchors = anchors();
        Anchor first = anchors.getFirst();
        if (anchors.size() == 1) {
            return new Mix(first.block(), first.block(), 0.0);
        }

        Anchor last = anchors.getLast();
        if (position <= first.position()) {
            return new Mix(first.block(), first.block(), 0.0);
        }
        if (position >= last.position()) {
            return new Mix(last.block(), last.block(), 0.0);
        }

        for (int i = 1; i < anchors.size(); ++i) {
            Anchor upper = anchors.get(i);
            if (position > upper.position()) {
                continue;
            }
            Anchor lower = anchors.get(i - 1);
            double span = upper.position() - lower.position();
            double share = span <= 0 ? 1.0 : (position - lower.position()) / span;
            return new Mix(lower.block(), upper.block(), dithered(Math.clamp(share, 0.0, 1.0)));
        }

        return new Mix(last.block(), last.block(), 0.0);
    }

    /** Narrows the mixing band: 100 uses the share as is, lower squeezes it to the middle, 0 is a hard edge. */
    private double dithered(double share) {
        if (dither >= MAX_DITHER) {
            return share;
        }
        if (dither <= MIN_DITHER) {
            return share < 0.5 ? 0.0 : 1.0;
        }
        double width = dither / (double) MAX_DITHER;
        return Math.clamp(0.5 + (share - 0.5) / width, 0.0, 1.0);
    }

    public record Mix(Block lower, Block upper, double upperShare) {
        public boolean isPure() {
            return lower.equals(upper) || upperShare <= 0.0 || upperShare >= 1.0;
        }

        public Block dominant() {
            return upperShare >= 0.5 ? upper : lower;
        }
    }

    private record Anchor(Block block, double position) {
    }

    private List<Anchor> anchorCache;

    /** One anchor per run of the same block, at the middle of its run; the first and last are pinned to the row ends. */
    private List<Anchor> anchors() {
        List<Anchor> cached = anchorCache;
        if (cached != null) {
            return cached;
        }

        List<Block> steps = steps();
        List<int[]> runs = new ArrayList<>();
        int runStart = 0;
        for (int i = 1; i < steps.size(); ++i) {
            if (!steps.get(i).equals(steps.get(runStart))) {
                runs.add(new int[]{runStart, i - 1});
                runStart = i;
            }
        }
        runs.add(new int[]{runStart, lastStep()});

        List<Anchor> anchors = new ArrayList<>(runs.size());
        for (int i = 0; i < runs.size(); ++i) {
            int[] run = runs.get(i);
            double position = (run[0] + run[1]) / 2.0;
            if (i == 0) {
                position = 0;
            } else if (i == runs.size() - 1) {
                position = lastStep();
            }
            anchors.add(new Anchor(steps.get(run[0]), position));
        }

        cached = List.copyOf(anchors);
        anchorCache = cached;
        return cached;
    }

    private double noise(Point blockPos) {
        long hash = seed;
        hash = hash * 0x9E3779B97F4A7C15L + blockPos.blockX();
        hash = hash * 0x9E3779B97F4A7C15L + blockPos.blockY();
        hash = hash * 0x9E3779B97F4A7C15L + blockPos.blockZ();

        hash ^= hash >>> 33;
        hash *= 0xFF51AFD7ED558CCDL;
        hash ^= hash >>> 33;
        hash *= 0xC4CEB9FE1A85EC53L;
        hash ^= hash >>> 33;

        return (hash >>> 11) * 0x1.0p-53;
    }

    @Override
    public String labelMM() {
        return TinkeredBlock.getNameMM(getFrom()) + "<gray> → " + TinkeredBlock.getNameMM(getTo());
    }

    @Override
    public Lore lore() {
        Lore lore = new Lore();
        lore.add(MiniText.mm("<gray>" + directionLabel()));
        lore.add(MiniText.mm("<gray>" + hex(fromColor) + " <dark_gray>→ <gray>" + hex(toColor)));
        if (dither < MAX_DITHER) {
            lore.add(MiniText.mm(Strings.text("build.patterns.impl.gradient.gradient-pattern.dithering-lore", "percent", dither)));
        }
        return lore;
    }

    public static String hex(int color) {
        return String.format("#%06X", color & 0xFFFFFF);
    }

    public String directionLabel() {
        return switch (axis) {
            case X -> reversed ? Strings.text("build.patterns.impl.gradient.gradient-pattern.direction.x-reversed")
                    : Strings.text("build.patterns.impl.gradient.gradient-pattern.direction.x-forward");
            case Y -> reversed ? Strings.text("build.patterns.impl.gradient.gradient-pattern.direction.y-reversed")
                    : Strings.text("build.patterns.impl.gradient.gradient-pattern.direction.y-forward");
            case Z -> reversed ? Strings.text("build.patterns.impl.gradient.gradient-pattern.direction.z-reversed")
                    : Strings.text("build.patterns.impl.gradient.gradient-pattern.direction.z-forward");
        };
    }

    public String endLabel(boolean start) {
        return switch (axis) {
            case X -> start == reversed ? Strings.text("build.patterns.impl.gradient.gradient-pattern.end.west")
                    : Strings.text("build.patterns.impl.gradient.gradient-pattern.end.east");
            case Y -> start == reversed ? Strings.text("build.patterns.impl.gradient.gradient-pattern.end.bottom")
                    : Strings.text("build.patterns.impl.gradient.gradient-pattern.end.top");
            case Z -> start == reversed ? Strings.text("build.patterns.impl.gradient.gradient-pattern.end.north")
                    : Strings.text("build.patterns.impl.gradient.gradient-pattern.end.south");
        };
    }

    @Override
    public ItemBuilder2 icon() {
        return new SingleBlockPattern(step(stepCount() / 2)).icon();
    }

    @Override
    public CreativePattern copy() {
        return new GradientPattern(fromColor, toColor, fromBlock, toBlock, pinned, axis, reversed, dither, blocks, spanFrom, spanTo, seed);
    }

    @Override
    public boolean canBePickedUp() {
        return true;
    }

    public static final Codec CODEC = new Codec();
    public static class Codec implements MinecraftCodec<GradientPattern> {
        /**
         * Format version, carried in the top byte of the first colour (colours are masked to 0xFFFFFF, so
         * older data reads as 0). A trailing optional field cannot work: a gradient can sit inside another
         * pattern, so available() would read the outer structure. Read a new field only from its version.
         */
        private static final int VERSION = 2;

        @Override
        public void encode(GradientPattern pattern, MinecraftOutputStream out) throws IOException {
            out.writeInt((VERSION << 24) | pattern.fromColor);
            out.writeInt(pattern.toColor);

            out.writeVarInt(pattern.pinned.size());
            for (Map.Entry<Integer, Block> entry : pattern.pinned.entrySet()) {
                out.writeVarInt(entry.getKey());
                out.write(new SingleBlockPattern(entry.getValue()), SingleBlockPattern.CODEC);
            }

            out.writeVarInt(pattern.axis.ordinal());
            out.writeBoolean(pattern.reversed);
            out.writeVarInt(pattern.spanFrom);
            out.writeVarInt(pattern.spanTo);
            out.writeLong(pattern.seed);
            out.writeVarInt(pattern.dither);
            out.writeVarInt(pattern.blocks);
            writeEnd(out, pattern.fromBlock);
            writeEnd(out, pattern.toBlock);
        }

        private static void writeEnd(MinecraftOutputStream out, Block block) throws IOException {
            out.writeBoolean(block != null);
            if (block != null) {
                out.write(new SingleBlockPattern(block), SingleBlockPattern.CODEC);
            }
        }

        private static Block readEnd(MinecraftInputStream in) throws IOException {
            return in.readBoolean() ? in.read(SingleBlockPattern.CODEC).getBlock() : null;
        }

        @Override
        public GradientPattern decode(MinecraftInputStream in) throws IOException {
            int tagged = in.readInt();
            int version = (tagged >>> 24) & 0xFF;
            int fromColor = tagged & 0xFFFFFF;
            int toColor = in.readInt();

            int pinnedCount = in.readVarInt();
            if (pinnedCount < 0 || pinnedCount > MAX_STEPS) {
                throw new IOException("Gradient claims " + pinnedCount + " pinned steps");
            }
            Map<Integer, Block> pinned = new HashMap<>(pinnedCount);
            for (int i = 0; i < pinnedCount; ++i) {
                int step = in.readVarInt();
                Block block = in.read(SingleBlockPattern.CODEC).getBlock();
                if (step > 0 && step < MAX_STEPS - 1) {
                    pinned.put(step, block);
                }
            }

            int axisOrdinal = in.readVarInt();
            Axis[] axes = Axis.values();
            Axis axis = axisOrdinal >= 0 && axisOrdinal < axes.length ? axes[axisOrdinal] : Axis.Y;

            boolean reversed = in.readBoolean();
            int spanFrom = in.readVarInt();
            int spanTo = in.readVarInt();
            long seed = in.readLong();

            int dither = in.readVarInt();
            int blocks = version >= 1 ? in.readVarInt() : AUTO_BLOCKS;
            Block fromBlock = version >= 2 ? readEnd(in) : null;
            Block toBlock = version >= 2 ? readEnd(in) : null;

            return new GradientPattern(fromColor, toColor, fromBlock, toBlock, pinned, axis, reversed, dither, blocks,
                    spanFrom, spanTo, seed);
        }
    }
}
