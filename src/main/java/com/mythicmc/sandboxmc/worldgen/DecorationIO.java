package com.mythicmc.sandboxmc.worldgen;

import com.google.gson.Gson;
import com.mythicmc.sandboxmc.worldedit.BlueprintIO;
import com.mythicmc.sandboxmc.worldedit.Clipboard;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The .sdec container, big-endian; each section is a 4-byte length then that many bytes: int magic 'SDC1', byte
 * version, then blobs: manifest JSON (listable alone), block grid (BlueprintIO.writeBlocks bytes), engine bundle
 * JSON. The manifest is first and small so a library menu lists a page without reading the block grid.
 */
public final class DecorationIO {

    private static final int MAGIC = 0x53444331;
    private static final byte VERSION = 1;
    private static final Gson GSON = new Gson();

    private DecorationIO() {
    }

    public static void write(Path file, Decoration deco) throws IOException {
        Path parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        byte[] manifestJson = GSON.toJson(deco.manifest).getBytes(StandardCharsets.UTF_8);
        byte[] blockBytes = encodeBlocks(deco.blocks);
        byte[] bundleJson = GSON.toJson(deco.bundle).getBytes(StandardCharsets.UTF_8);

        try (DataOutputStream out = new DataOutputStream(
                new BufferedOutputStream(Files.newOutputStream(file)))) {
            out.writeInt(MAGIC);
            out.writeByte(VERSION);
            writeBlob(out, manifestJson);
            writeBlob(out, blockBytes);
            writeBlob(out, bundleJson);
        }
    }

    public static Decoration read(Path file) throws IOException {
        try (DataInputStream in = new DataInputStream(
                new BufferedInputStream(Files.newInputStream(file)))) {
            if (in.readInt() != MAGIC) {
                throw new IOException("Not a decoration file: " + file);
            }
            int version = in.readUnsignedByte();
            if (version != VERSION) {
                throw new IOException("Unsupported decoration version " + version + " in " + file);
            }
            byte[] manifestJson = readBlob(in);
            byte[] blockBytes = readBlob(in);
            byte[] bundleJson = readBlob(in);

            DecorationManifest manifest = GSON.fromJson(
                    new String(manifestJson, StandardCharsets.UTF_8), DecorationManifest.class);
            Clipboard blocks = decodeBlocks(blockBytes);
            DecorationBundle bundle = GSON.fromJson(
                    new String(bundleJson, StandardCharsets.UTF_8), DecorationBundle.class);
            if (bundle == null) {
                bundle = new DecorationBundle();
            }
            return new Decoration(manifest, blocks, bundle);
        }
    }

    private static byte[] encodeBlocks(Clipboard clip) throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(buf)) {
            BlueprintIO.writeBlocks(out, clip);
        }
        return buf.toByteArray();
    }

    private static Clipboard decodeBlocks(byte[] bytes) throws IOException {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes))) {
            return BlueprintIO.readBlocks(in);
        }
    }

    private static void writeBlob(DataOutputStream out, byte[] data) throws IOException {
        out.writeInt(data.length);
        out.write(data);
    }

    private static byte[] readBlob(DataInputStream in) throws IOException {
        int len = in.readInt();
        byte[] data = new byte[len];
        in.readFully(data);
        return data;
    }
}
