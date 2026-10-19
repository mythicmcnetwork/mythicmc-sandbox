package com.mythicmc.sandboxmc.sign;

import net.kyori.adventure.nbt.BinaryTagTypes;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.kyori.adventure.nbt.ListBinaryTag;
import net.minestom.server.instance.block.Block;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Sign persistence: these tags are the block-entity tags blocks-and-stuff declares, so they reach other clients and the
 * Anvil save. A face rebuilt wrong comes back blank.
 */
class PlacedSignsTest {

    private static List<String> messages(Block sign, String face) {
        ListBinaryTag list = sign.nbt().getCompound(face).getList("messages", BinaryTagTypes.COMPOUND);
        return list.stream().map(tag -> ((CompoundBinaryTag) tag).getString("text")).toList();
    }

    @Test
    void frontTextIsStoredAsFourComponentLines() {
        Block written = PlacedSigns.written(Block.OAK_SIGN, List.of("hello", "there"), true);

        // Always four, so a shortened edit clears the lines it dropped rather than leaving them.
        assertEquals(List.of("hello", "there", "", ""), messages(written, "front_text"));
        assertEquals(List.of("", "", "", ""), messages(written, "back_text"));
    }

    @Test
    void writingOneFaceLeavesTheOtherAlone() {
        Block front = PlacedSigns.written(Block.OAK_SIGN, List.of("front"), true);
        Block both = PlacedSigns.written(front, List.of("back"), false);

        assertEquals(List.of("front", "", "", ""), messages(both, "front_text"));
        assertEquals(List.of("back", "", "", ""), messages(both, "back_text"));
    }

    @Test
    void dyeAndGlowSurviveARewrite() {
        CompoundBinaryTag dyed = CompoundBinaryTag.builder()
                .put("front_text", CompoundBinaryTag.builder()
                        .putString("color", "lime")
                        .putByte("has_glowing_text", (byte) 1)
                        .build())
                .build();
        Block written = PlacedSigns.written(Block.OAK_SIGN.withNbt(dyed), List.of("new"), true);

        CompoundBinaryTag face = written.nbt().getCompound("front_text");
        assertEquals("lime", face.getString("color"));
        assertEquals((byte) 1, face.getByte("has_glowing_text"));
        assertEquals(List.of("new", "", "", ""), messages(written, "front_text"));
    }

    @Test
    void waxedFlagCarriesOver() {
        CompoundBinaryTag waxed = CompoundBinaryTag.builder().putByte("is_waxed", (byte) 1).build();
        Block written = PlacedSigns.written(Block.OAK_SIGN.withNbt(waxed), List.of("x"), true);

        assertEquals((byte) 1, written.nbt().getByte("is_waxed"));
    }
}
