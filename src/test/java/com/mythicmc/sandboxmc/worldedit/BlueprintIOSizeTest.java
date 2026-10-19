package com.mythicmc.sandboxmc.worldedit;

import net.minestom.server.instance.block.Block;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** A garbled or crafted grid size must fail the read, never overflow into a bad array allocation. */
class BlueprintIOSizeTest {

    @Test
    void anOverflowingGridIsRejected() throws IOException {
        // 65536 * 65536 * 1 wraps to 0 in int arithmetic.
        assertThrows(IOException.class, () -> BlueprintIO.readBlocks(grid(65_536, 65_536, 1)));
        assertThrows(IOException.class, () -> BlueprintIO.readBlocks(grid(64, 64, 64)), "past the edit volume");
    }

    @Test
    void anOverlongVarintIsRejected() {
        byte[] bytes = {(byte) 0xFF, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, 0x01};
        assertThrows(IOException.class, () -> BlueprintIO.readBlocks(new DataInputStream(new ByteArrayInputStream(bytes))));
    }

    @Test
    void aNormalGridRoundTrips() throws IOException {
        Block[] cells = new Block[2 * 3 * 4];
        for (int i = 0; i < cells.length; i++) {
            cells[i] = i % 2 == 0 ? Block.STONE : Block.AIR;
        }
        Clipboard clip = Clipboard.of(2, 3, 4, 0, 0, 0, cells);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        BlueprintIO.writeBlocks(new DataOutputStream(bytes), clip);
        Clipboard back = BlueprintIO.readBlocks(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));
        assertEquals(clip.volume(), back.volume());
        assertEquals(Block.STONE, back.at(0, 0, 0));
        assertEquals(Block.AIR, back.at(0, 0, 1));
    }

    private static DataInputStream grid(int dx, int dy, int dz) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        for (int v : new int[]{dx, dy, dz, 0, 0, 0, 0, 0}) {
            int value = v;
            while ((value & ~0x7F) != 0) {
                bytes.write((value & 0x7F) | 0x80);
                value >>>= 7;
            }
            bytes.write(value);
        }
        return new DataInputStream(new ByteArrayInputStream(bytes.toByteArray()));
    }
}
