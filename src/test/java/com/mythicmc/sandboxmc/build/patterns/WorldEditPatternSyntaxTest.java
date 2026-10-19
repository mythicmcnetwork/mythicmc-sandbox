package com.mythicmc.sandboxmc.build.patterns;

import com.mythicmc.sandboxmc.build.commands.patterns.ArgumentPattern;
import com.mythicmc.sandboxmc.build.commands.patterns.PatternParseException;
import com.mythicmc.sandboxmc.build.patterns.impl.SingleBlockPattern;
import com.mythicmc.sandboxmc.build.patterns.impl.weighted.WeightedPattern;
import com.mythicmc.sandboxmc.build.support.WeightedEntry;
import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.block.Block;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldEditPatternSyntaxTest {
    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException ignored) {
        }
    }

    private static List<WeightedEntry<CreativePattern>> entries(String input) {
        return assertInstanceOf(WeightedPattern.class, ArgumentPattern.parsePattern(input)).getChildrenAndWeights();
    }

    private static Block block(WeightedEntry<CreativePattern> entry) {
        return assertInstanceOf(SingleBlockPattern.class, entry.type()).getBlock();
    }

    @Test
    void singleBlockStaysSingle() {
        CreativePattern pattern = ArgumentPattern.parsePattern("minecraft:STONE");
        assertEquals(Block.STONE, assertInstanceOf(SingleBlockPattern.class, pattern).getBlock());
    }

    @Test
    void commaListWeighsEachEntryOne() {
        List<WeightedEntry<CreativePattern>> entries = entries("stone,dirt,stone");
        assertEquals(3, entries.size());
        entries.forEach(entry -> assertEquals(1, entry.weight()));
    }

    @Test
    void percentWeightsAreRelative() {
        List<WeightedEntry<CreativePattern>> entries = entries("50%stone,25%dirt,grass_block");
        assertEquals(List.of(50, 25, 1), entries.stream().map(WeightedEntry::weight).toList());
        assertEquals(Block.DIRT, block(entries.get(1)));
    }

    @Test
    void weightOnALoneBlockIsAccepted() {
        assertEquals(1, entries("50%stone").size());
    }

    @Test
    void decimalWeightsScaleTogether() {
        assertEquals(List.of(125, 10), entries("12.5%stone,dirt").stream().map(WeightedEntry::weight).toList());
    }

    @Test
    void commasInsideBlockStatesDoNotSplit() {
        List<WeightedEntry<CreativePattern>> entries = entries("oak_stairs[facing=east,half=top],stone");
        assertEquals(2, entries.size());
        assertEquals("top", block(entries.get(0)).getProperty("half"));
    }

    @Test
    void starPicksAmongEveryMatchingState() {
        assertEquals(3, entries("*oak_log").size());
        List<WeightedEntry<CreativePattern>> east = entries("*oak_stairs[facing=east]");
        assertTrue(east.stream().allMatch(entry -> block(entry).getProperty("facing").equals("east")));
        assertEquals(Block.OAK_STAIRS.possibleStates().size() / 4, east.size());
    }

    @Test
    void doubleHashExpandsABlockTag() {
        List<WeightedEntry<CreativePattern>> wool = entries("##wool");
        assertEquals(16, wool.size());
        assertTrue(wool.stream().allMatch(entry -> block(entry).key().value().endsWith("_wool")));
    }

    @Test
    void badInputIsRejected() {
        assertThrows(PatternParseException.class, () -> ArgumentPattern.parsePattern("stone,,dirt"));
        assertThrows(PatternParseException.class, () -> ArgumentPattern.parsePattern("0%stone"));
        assertThrows(PatternParseException.class, () -> ArgumentPattern.parsePattern("x%stone"));
        assertThrows(PatternParseException.class, () -> ArgumentPattern.parsePattern("##not_a_tag"));
        assertThrows(PatternParseException.class, () -> ArgumentPattern.parsePattern("hand"));
    }
}
