package com.mythicmc.sandboxmc.build.patterns;

import com.mythicmc.sandboxmc.build.patterns.impl.gradient.GradientPalette;
import com.mythicmc.sandboxmc.build.patterns.impl.gradient.GradientPattern;
import com.mythicmc.sandboxmc.build.support.Axis;
import com.mythicmc.sandboxmc.build.support.io.MinecraftInputStream;
import com.mythicmc.sandboxmc.build.support.io.MinecraftOutputStream;
import net.minestom.server.MinecraftServer;
import net.minestom.server.collision.BoundingBox;
import net.minestom.server.coordinate.BlockVec;
import net.minestom.server.coordinate.Vec;
import net.minestom.server.instance.block.Block;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GradientPatternTest {
    private static final BoundingBox REGION = new BoundingBox(new Vec(0, 0, 0), new Vec(1, 16, 1));

    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException ignored) {
        }
    }

    private static GradientPattern topToBottom(Block from, Block to) {
        return new GradientPattern(GradientPalette.packedRgb(from), GradientPalette.packedRgb(to),
                Map.of(), Axis.Y, true, 0, 15, 1234L);
    }

    @Test
    void theRowStartsAndEndsOnThePickedBlocks() {
        List<Block> steps = topToBottom(Block.STONE, Block.DEEPSLATE).steps();

        assertTrue(steps.size() >= GradientPattern.MIN_STEPS && steps.size() <= GradientPattern.MAX_STEPS,
                "expected the row to be between the two limits, got " + steps);
        assertEquals(Block.STONE, steps.getFirst());
        assertEquals(Block.DEEPSLATE, steps.getLast());
    }

    @Test
    void aFadeBetweenTwoColoursPassesThroughRealBlocksInBetween() {
        List<Block> steps = topToBottom(Block.WHITE_CONCRETE, Block.BLACK_CONCRETE).steps();

        assertEquals(GradientPattern.MAX_STEPS, steps.size(),
                "white to black is far enough to fill the whole row, got " + steps);
    }

    @Test
    void theBlocksOnTheEndsSurviveTheCodec() throws Exception {
        GradientPattern original = topToBottom(Block.STONE, Block.DEEPSLATE)
                .withFromBlock(Block.GLASS)
                .withToBlock(Block.GOLD_BLOCK);

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        CreativePattern.CODEC.encode(original, new MinecraftOutputStream(bytes));
        GradientPattern decoded = (GradientPattern)
                CreativePattern.CODEC.decode(new MinecraftInputStream(bytes.toByteArray()));

        assertEquals(Block.GLASS, decoded.getFrom());
        assertEquals(Block.GOLD_BLOCK, decoded.getTo());
        assertEquals(original.steps(), decoded.steps());
    }

    @Test
    void noBlockTurnsUpTwiceInTheSameFade() {
        for (Block[] ends : new Block[][]{
                {Block.STONE, Block.DEEPSLATE},
                {Block.WHITE_CONCRETE, Block.BLACK_CONCRETE},
                {Block.SAND, Block.RED_SAND},
                {Block.OAK_PLANKS, Block.SPRUCE_PLANKS}}) {
            List<Block> steps = topToBottom(ends[0], ends[1]).steps();

            assertEquals(steps.size(), steps.stream().distinct().count(),
                    ends[0].name() + " to " + ends[1].name() + " repeats a block: " + steps);
            assertTrue(steps.size() >= GradientPattern.MIN_STEPS,
                    ends[0].name() + " to " + ends[1].name() + " is too short: " + steps);
            assertTrue(steps.size() <= GradientPattern.MAX_STEPS,
                    ends[0].name() + " to " + ends[1].name() + " is too long: " + steps);
        }
    }

    @Test
    void twoEndsOfTheSameColourStillFillTheShortestFade() {
        List<Block> steps = topToBottom(Block.STONE, Block.STONE).steps();

        assertEquals(GradientPattern.MIN_STEPS, steps.size(), "got " + steps);
        assertEquals(steps.size(), steps.stream().distinct().count(), "got " + steps);
    }

    @Test
    void anEndKeepsTheExactBlockPutOnIt() {
        GradientPattern gradient = topToBottom(Block.STONE, Block.DEEPSLATE).withToBlock(Block.GOLD_BLOCK);

        assertEquals(Block.GOLD_BLOCK, gradient.getTo());
        assertEquals(Block.GOLD_BLOCK, gradient.steps().getLast());
        assertEquals(GradientPalette.packedRgb(Block.GOLD_BLOCK), gradient.getToColor(),
                "the block still sets the colour the fade runs to");

        GradientPattern typed = gradient.withToColor(0x000000);
        assertNull(typed.getEndBlock(false));
        assertNotEquals(Block.GOLD_BLOCK, typed.getTo());
    }

    @Test
    void aLightBlueBlockIsNotSwappedForACyanOne() {
        // LIGHT must not ban LIGHT_BLUE_ and LIGHT_GRAY_ blocks along with the light source.
        assertEquals(Block.LIGHT_BLUE_CONCRETE,
                GradientPalette.nearest(GradientPalette.rgb(Block.LIGHT_BLUE_CONCRETE)[0],
                        GradientPalette.rgb(Block.LIGHT_BLUE_CONCRETE)[1],
                        GradientPalette.rgb(Block.LIGHT_BLUE_CONCRETE)[2]));
    }

    @Test
    void aFadeWithBlocksToSpareFillsTheWholeRow() {
        for (Block[] ends : new Block[][]{
                {Block.STONE, Block.DEEPSLATE},
                {Block.WHITE_CONCRETE, Block.BLACK_CONCRETE},
                {Block.SAND, Block.RED_SAND},
                {Block.GRASS_BLOCK, Block.SAND}}) {
            GradientPattern gradient = topToBottom(ends[0], ends[1]);

            assertEquals(GradientPattern.MAX_STEPS, gradient.stepCount(),
                    ends[0].name() + " to " + ends[1].name() + " should fill the row: " + gradient.steps());
            assertFalse(gradient.canAddBlock());
        }
    }

    @Test
    void twoColoursWithNothingBetweenThemComeUpShort() {
        GradientPattern gradient = topToBottom(Block.STONE, Block.COBBLESTONE);

        assertTrue(gradient.stepCount() < GradientPattern.MAX_STEPS, "got " + gradient.steps());
        assertTrue(gradient.canAddBlock(), "a short fade has room to be asked for more");
    }

    @Test
    void askingForMoreBlocksLengthensAShortFadeAndKeepsThemDistinct() {
        GradientPattern gradient = topToBottom(Block.STONE, Block.COBBLESTONE);
        assertEquals(GradientPattern.MIN_STEPS, gradient.stepCount(), "got " + gradient.steps());

        while (gradient.canAddBlock()) {
            int before = gradient.stepCount();
            gradient = gradient.withOneMoreBlock();

            assertEquals(before + 1, gradient.stepCount(), "got " + gradient.steps());
            assertEquals(gradient.stepCount(), gradient.steps().stream().distinct().count(),
                    "got " + gradient.steps());
            assertEquals(Block.STONE, gradient.steps().getFirst());
            assertEquals(Block.COBBLESTONE, gradient.steps().getLast());
        }

        assertEquals(GradientPattern.MAX_STEPS, gradient.stepCount());
    }

    @Test
    void sneakingBackDownShortensAFadeToTheMinimum() {
        GradientPattern gradient = topToBottom(Block.WHITE_CONCRETE, Block.BLACK_CONCRETE);
        assertEquals(GradientPattern.MAX_STEPS, gradient.stepCount());

        while (gradient.canRemoveBlock()) {
            int before = gradient.stepCount();
            gradient = gradient.withOneFewerBlock();
            assertEquals(before - 1, gradient.stepCount(), "got " + gradient.steps());
        }

        assertEquals(GradientPattern.MIN_STEPS, gradient.stepCount());
        assertFalse(gradient.canRemoveBlock());
    }

    @Test
    void inBetweenStepsGetDarkerFromAWhiteEndToABlackOne() {
        List<Block> steps = topToBottom(Block.WHITE_WOOL, Block.BLACK_WOOL).steps();

        int firstBrightness = brightness(steps.getFirst());
        int lastBrightness = brightness(steps.getLast());
        assertTrue(firstBrightness > lastBrightness, "white should start brighter than black");

        for (int i = 1; i < steps.size(); ++i) {
            assertTrue(brightness(steps.get(i)) <= brightness(steps.get(i - 1)),
                    "step " + i + " (" + steps.get(i).name() + ") is brighter than the one before it");
        }
    }

    private static int brightness(Block block) {
        int[] rgb = GradientPalette.rgb(block);
        return rgb == null ? 0 : rgb[0] + rgb[1] + rgb[2];
    }

    @Test
    void aPinnedStepOverridesTheFillAndCanBeHandedBack() {
        GradientPattern gradient = topToBottom(Block.WHITE_CONCRETE, Block.BLACK_CONCRETE);
        assertTrue(gradient.lastStep() > 4, "this test needs a row with a step 4 in the middle");
        Block filled = gradient.step(4);

        GradientPattern pinned = gradient.withPinned(4, Block.GOLD_BLOCK);
        assertTrue(pinned.isPinned(4));
        assertEquals(Block.GOLD_BLOCK, pinned.step(4));

        GradientPattern unpinned = pinned.withUnpinned(4);
        assertFalse(unpinned.isPinned(4));
        assertEquals(filled, unpinned.step(4));
    }

    @Test
    void pinningAnEndPicksThatEndRatherThanAddingAStep() {
        GradientPattern gradient = topToBottom(Block.STONE, Block.DEEPSLATE)
                .withPinned(0, Block.SAND)
                .withPinned(topToBottom(Block.STONE, Block.DEEPSLATE).lastStep(), Block.RED_SAND);

        assertEquals(0xDBCFA3, gradient.getFromColor());
        assertEquals(0xBF6721, gradient.getToColor());
        assertFalse(gradient.isPinned(0));
    }

    @Test
    void endsOfTheRegionAreTheEndsOfTheFade() {
        GradientPattern gradient = topToBottom(Block.STONE, Block.DEEPSLATE);
        PatternContext context = PatternContext.of(REGION);

        assertEquals(Block.DEEPSLATE, gradient.computeBlock(null, new BlockVec(0, 0, 0), context));
        assertEquals(Block.STONE, gradient.computeBlock(null, new BlockVec(0, 15, 0), context));
    }

    @Test
    void fallsBackToItsOwnSpanWithNoRegion() {
        GradientPattern gradient = topToBottom(Block.STONE, Block.DEEPSLATE);

        assertEquals(Block.DEEPSLATE, gradient.computeBlock(null, new BlockVec(0, 0, 0), PatternContext.NONE));
        assertEquals(Block.STONE, gradient.computeBlock(null, new BlockVec(0, 15, 0), PatternContext.NONE));
    }

    @Test
    void aFillIsGradedTopToBottomRatherThanSplitInHalf() {
        GradientPattern gradient = topToBottom(Block.STONE, Block.DEEPSLATE);
        PatternContext context = PatternContext.of(new BoundingBox(new Vec(0, 0, 0), new Vec(16, 16, 16)));

        Set<Block> used = new HashSet<>();
        int speckledLayers = 0;
        for (int y = 0; y < 16; ++y) {
            Set<Block> inLayer = new HashSet<>();
            for (int x = 0; x < 16; ++x) {
                for (int z = 0; z < 16; ++z) {
                    inLayer.add(gradient.computeBlock(null, new BlockVec(x, y, z), context));
                }
            }
            used.addAll(inLayer);
            if (inLayer.size() > 1) {
                ++speckledLayers;
            }
        }

        assertTrue(used.size() >= 6, "expected the fill to pass through several blocks, used " + used);
        assertTrue(speckledLayers >= 8, "expected most layers to be speckled, only " + speckledLayers + " were");
    }

    @Test
    void theMixShiftsAcrossTheWholeRow() {
        GradientPattern gradient = topToBottom(Block.STONE, Block.DEEPSLATE);

        assertTrue(gradient.mixAt(2.25).upperShare() < gradient.mixAt(2.75).upperShare());
        assertFalse(gradient.mixAt(2.5).isPure(), "halfway between two steps should be a mix");

        assertEquals(gradient.step(0), gradient.mixAt(0).dominant());
        assertEquals(gradient.step(gradient.lastStep()),
                gradient.mixAt(gradient.lastStep()).dominant());
    }

    @Test
    void theSpeckleIsTheSameEveryTimeTheSameEditRuns() {
        GradientPattern gradient = topToBottom(Block.STONE, Block.DEEPSLATE);
        PatternContext context = PatternContext.of(REGION);
        BlockVec middle = new BlockVec(0, 8, 0);

        Block first = gradient.computeBlock(null, middle, context);
        assertEquals(first, gradient.computeBlock(null, middle, context));
    }

    @Test
    void turningDitheringDownTightensTheBandAndZeroIsAHardEdge() {
        GradientPattern full = topToBottom(Block.STONE, Block.DEEPSLATE);
        GradientPattern tight = full.withDither(40);
        GradientPattern hard = full.withDither(0);

        // A quarter of the way between two steps, a full fade already has some of the second block;
        // a tight one has less or none of it, because the mixing is squeezed towards the middle.
        assertTrue(tight.mixAt(2.25).upperShare() < full.mixAt(2.25).upperShare());

        for (double position = 0; position <= hard.lastStep(); position += 0.25) {
            assertTrue(hard.mixAt(position).isPure(), position + " should not be mixed at 0% dithering");
        }
    }

    @Test
    void roundTripsThroughTheCodec() throws Exception {
        GradientPattern original = new GradientPattern(0xDBCFA3, 0xBF6721,
                Map.of(2, Block.GOLD_BLOCK), Axis.X, false, 65, 4, 40, 55L);

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        CreativePattern.CODEC.encode(original, new MinecraftOutputStream(bytes));
        CreativePattern decoded = CreativePattern.CODEC.decode(new MinecraftInputStream(bytes.toByteArray()));

        assertEquals(GradientPattern.class, decoded.getClass());
        GradientPattern gradient = (GradientPattern) decoded;
        assertEquals(Block.SAND, gradient.getFrom());
        assertEquals(Block.RED_SAND, gradient.getTo());
        assertEquals(Block.GOLD_BLOCK, gradient.step(2));
        assertEquals(Axis.X, gradient.getAxis());
        assertNotEquals(true, gradient.isReversed());
        assertEquals(4, gradient.getSpanFrom());
        assertEquals(40, gradient.getSpanTo());
        assertEquals(65, gradient.getDither());
        assertEquals(GradientPattern.AUTO_BLOCKS, gradient.getBlocks());
    }

    @Test
    void theLengthAPlayerAskedForSurvivesTheCodec() throws Exception {
        GradientPattern original = topToBottom(Block.STONE, Block.COBBLESTONE).withBlocks(7);

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        CreativePattern.CODEC.encode(original, new MinecraftOutputStream(bytes));
        GradientPattern decoded = (GradientPattern)
                CreativePattern.CODEC.decode(new MinecraftInputStream(bytes.toByteArray()));

        assertEquals(7, decoded.getBlocks());
        assertEquals(7, decoded.stepCount());
        assertEquals(original.steps(), decoded.steps());
    }

    /**
     * The length field is the first written behind a version tag; older gradients must keep loading. Written by hand
     * because the byte layout is the point.
     */
    @Test
    void aGradientWrittenBeforeTheLengthFieldStillLoads() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (MinecraftOutputStream out = new MinecraftOutputStream(bytes)) {
            out.writeInt(GradientPalette.packedRgb(Block.STONE)); // no version tag: the top byte is 0
            out.writeInt(GradientPalette.packedRgb(Block.DEEPSLATE));
            out.writeVarInt(0); // no pinned steps
            out.writeVarInt(Axis.Y.ordinal());
            out.writeBoolean(true);
            out.writeVarInt(0);
            out.writeVarInt(15);
            out.writeLong(1234L);
            out.writeVarInt(80); // dithering, the last field version 0 knew about
        }

        GradientPattern gradient = GradientPattern.CODEC.decode(new MinecraftInputStream(bytes.toByteArray()));

        assertEquals(Block.STONE, gradient.getFrom());
        assertEquals(Block.DEEPSLATE, gradient.getTo());
        assertEquals(80, gradient.getDither());
        assertEquals(GradientPattern.AUTO_BLOCKS, gradient.getBlocks());
        assertNull(gradient.getEndBlock(true));
        assertNull(gradient.getEndBlock(false));
    }
}
