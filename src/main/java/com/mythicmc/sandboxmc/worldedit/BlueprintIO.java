package com.mythicmc.sandboxmc.worldedit;

import net.minestom.server.instance.block.Block;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The {@code .sbp} blueprint format. Big-endian; varints are unsigned LEB128, zvints zig-zagged.
 * <pre>
 *   int 'SBP1', byte version, utf name/authorUuid/authorName (header, so a shared file stands alone),
 *   long createdMillis, long blockCount (non-air), vint dx dy dz, zvint ox oy oz (min-corner offset),
 *   vint paletteSize + UTF block states, vint runCount + (vint length, vint paletteIndex) runs
 * </pre>
 * Cells are a palette of {@link Block#state()} plus RLE of indices in {@link Clipboard}'s {@code (i*dy+j)*dz+k} order.
 * An unknown state (a block removed in a later version) degrades to air rather than failing the load.
 */
public final class BlueprintIO {

    private static final int MAGIC = 0x53425031;
    private static final byte VERSION = 1;

    private BlueprintIO() {
    }

    static void write(Path file, Clipboard clip, BlueprintMeta meta) throws IOException {
        Path parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (DataOutputStream out = new DataOutputStream(
                new BufferedOutputStream(Files.newOutputStream(file)))) {
            out.writeInt(MAGIC);
            out.writeByte(VERSION);
            out.writeUTF(meta.name());
            out.writeUTF(meta.authorUuid());
            out.writeUTF(meta.authorName());
            out.writeLong(meta.createdMillis());
            out.writeLong(meta.blockCount());
            writeBlocks(out, clip);
        }
    }

    static Clipboard read(Path file) throws IOException {
        try (DataInputStream in = new DataInputStream(
                new BufferedInputStream(Files.newInputStream(file)))) {
            if (in.readInt() != MAGIC) {
                throw new IOException("Not a blueprint file: " + file);
            }
            int version = in.readUnsignedByte();
            if (version != VERSION) {
                throw new IOException("Unsupported blueprint version " + version + " in " + file);
            }
            in.readUTF();   // name        - the listing comes from the index, so the header is skipped
            in.readUTF();
            in.readUTF();
            in.readLong();
            in.readLong();
            return readBlocks(in);
        }
    }

    /**
     * Writes only the block grid (dimensions, anchor offsets, palette, RLE runs), with no file header. Shared by the
     * {@code .sbp} writer and the decoration container ({@code worldgen}), so both store blocks identically.
     */
    public static void writeBlocks(DataOutputStream out, Clipboard clip) throws IOException {
        Map<String, Integer> paletteIndex = new LinkedHashMap<>();
        List<String> palette = new ArrayList<>();
        int total = clip.dx * clip.dy * clip.dz;
        int[] cells = new int[total];
        int n = 0;
        for (int i = 0; i < clip.dx; i++) {
            for (int j = 0; j < clip.dy; j++) {
                for (int k = 0; k < clip.dz; k++) {
                    String state = clip.at(i, j, k).state();
                    Integer idx = paletteIndex.get(state);
                    if (idx == null) {
                        idx = palette.size();
                        paletteIndex.put(state, idx);
                        palette.add(state);
                    }
                    cells[n++] = idx;
                }
            }
        }

        List<int[]> runs = new ArrayList<>();
        if (total > 0) {
            int runLen = 1;
            for (int i = 1; i <= total; i++) {
                if (i < total && cells[i] == cells[i - 1]) {
                    runLen++;
                } else {
                    runs.add(new int[]{runLen, cells[i - 1]});
                    runLen = 1;
                }
            }
        }

        writeVarInt(out, clip.dx);
        writeVarInt(out, clip.dy);
        writeVarInt(out, clip.dz);
        writeZigZag(out, clip.ox);
        writeZigZag(out, clip.oy);
        writeZigZag(out, clip.oz);
        writeVarInt(out, palette.size());
        for (String state : palette) {
            out.writeUTF(state);
        }
        writeVarInt(out, runs.size());
        for (int[] run : runs) {
            writeVarInt(out, run[0]);
            writeVarInt(out, run[1]);
        }
    }

    public static Clipboard readBlocks(DataInputStream in) throws IOException {
        int dx = readVarInt(in);
        int dy = readVarInt(in);
        int dz = readVarInt(in);
        int ox = readZigZag(in);
        int oy = readZigZag(in);
        int oz = readZigZag(in);

        // Checked in long before allocating: an int product overflowed, so a garbled size could ask for a negative or
        // huge array. Every writer caps at this volume.
        long volume = (long) dx * dy * dz;
        if (dx < 0 || dy < 0 || dz < 0 || volume > WorldEdit.MAX_EDIT_VOLUME) {
            throw new IOException("Blueprint grid " + dx + "x" + dy + "x" + dz + " is past the "
                    + WorldEdit.MAX_EDIT_VOLUME + "-block limit");
        }
        int paletteSize = readVarInt(in);
        if (paletteSize < 0 || paletteSize > volume) {
            throw new IOException("Blueprint palette size " + paletteSize + " does not fit a " + volume + "-block grid");
        }
        Block[] palette = new Block[paletteSize];
        for (int p = 0; p < paletteSize; p++) {
            Block block = Block.fromState(in.readUTF());
            palette[p] = block != null ? block : Block.AIR;
        }

        int total = (int) volume;
        Block[] blocks = new Block[total];
        int runCount = readVarInt(in);
        int pos = 0;
        for (int r = 0; r < runCount; r++) {
            int length = readVarInt(in);
            int value = readVarInt(in);
            Block block = value >= 0 && value < paletteSize ? palette[value] : Block.AIR;
            for (int c = 0; c < length && pos < total; c++) {
                blocks[pos++] = block;
            }
        }
        while (pos < total) {
            blocks[pos++] = Block.AIR; // defensive: pad a truncated/garbled tail with air
        }
        return Clipboard.of(dx, dy, dz, ox, oy, oz, blocks);
    }

    private static void writeVarInt(DataOutputStream out, int value) throws IOException {
        while ((value & ~0x7F) != 0) {
            out.writeByte((value & 0x7F) | 0x80);
            value >>>= 7;
        }
        out.writeByte(value);
    }

    private static int readVarInt(DataInputStream in) throws IOException {
        int value = 0;
        int shift = 0;
        int b;
        do {
            if (shift > 28) {
                throw new IOException("Blueprint varint is longer than 5 bytes");
            }
            b = in.readUnsignedByte();
            value |= (b & 0x7F) << shift;
            shift += 7;
        } while ((b & 0x80) != 0);
        return value;
    }

    private static void writeZigZag(DataOutputStream out, int value) throws IOException {
        writeVarInt(out, (value << 1) ^ (value >> 31));
    }

    private static int readZigZag(DataInputStream in) throws IOException {
        int n = readVarInt(in);
        return (n >>> 1) ^ -(n & 1);
    }
}
