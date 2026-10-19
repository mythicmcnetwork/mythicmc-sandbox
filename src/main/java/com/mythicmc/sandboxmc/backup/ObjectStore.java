package com.mythicmc.sandboxmc.backup;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Content-addressed blob store: write once, never delete. Retention belongs to something outside the
 * server so a server bug cannot destroy history. The hash is computed while
 * streaming to a temp file that is then atomically moved, so a crash leaves a stray temp file, not a
 * truncated object. Sharded by the first hash byte (objects/ab/abcd...).
 */
public final class ObjectStore {

    private static final Logger LOGGER = LoggerFactory.getLogger(ObjectStore.class);
    private static final String ALGORITHM = "SHA-256";

    private final Path root;

    /** the objects/ directory; created on first write. */
    public ObjectStore(Path root) {
        this.root = root;
    }

    /** Idempotent; the source is only read. */
    public String put(Path source) throws IOException {
        Path temp = Files.createTempFile(tempDir(), "put-", ".tmp");
        String hash;
        try {
            MessageDigest digest = newDigest();
            try (InputStream in = new DigestInputStream(Files.newInputStream(source), digest);
                 OutputStream out = Files.newOutputStream(temp)) {
                in.transferTo(out);
            }
            hash = HexFormat.of().formatHex(digest.digest());
            Path target = pathFor(hash);
            if (Files.exists(target)) {
                // Already stored: the hash is the content, nothing to reconcile.
                Files.deleteIfExists(temp);
                return hash;
            }
            Files.createDirectories(target.getParent());
            // ATOMIC_MOVE so a reader never sees a partial object; falls back to a plain move across
            // filesystems.
            try {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicUnsupported) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return hash;
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    public void copyTo(String hash, Path dest) throws IOException {
        Path source = pathFor(hash);
        if (!Files.exists(source)) {
            throw new IOException("object missing from store: " + hash);
        }
        Files.createDirectories(dest.getParent());
        MessageDigest digest = newDigest();
        try (InputStream in = new DigestInputStream(Files.newInputStream(source), digest);
             OutputStream out = Files.newOutputStream(dest)) {
            in.transferTo(out);
        }
        String actual = HexFormat.of().formatHex(digest.digest());
        if (!actual.equals(hash)) {
            // The object rotted on disk: do not leave the corrupt copy where it could pass for a
            // restore.
            Files.deleteIfExists(dest);
            throw new IOException("object " + hash + " is corrupt on disk (reads back as " + actual + ")");
        }
    }

    public boolean verify(String hash) {
        Path source = pathFor(hash);
        if (!Files.exists(source)) {
            return false;
        }
        try {
            MessageDigest digest = newDigest();
            try (InputStream in = new DigestInputStream(Files.newInputStream(source), digest)) {
                in.transferTo(OutputStream.nullOutputStream());
            }
            return HexFormat.of().formatHex(digest.digest()).equals(hash);
        } catch (IOException e) {
            LOGGER.warn("Could not verify object {}: {}", hash, e.getMessage());
            return false;
        }
    }

    /** Cheap enough for a manifest sweep. */
    public boolean has(String hash) {
        return Files.exists(pathFor(hash));
    }

    public long sizeOf(String hash) {
        try {
            Path p = pathFor(hash);
            return Files.exists(p) ? Files.size(p) : 0;
        } catch (IOException e) {
            return 0;
        }
    }

    private Path pathFor(String hash) {
        return root.resolve(hash.substring(0, 2)).resolve(hash);
    }

    /** Inside the store so the move into place stays on one filesystem. */
    private Path tempDir() throws IOException {
        Path temp = root.resolve("tmp");
        Files.createDirectories(temp);
        return temp;
    }

    private static MessageDigest newDigest() {
        try {
            return MessageDigest.getInstance(ALGORITHM);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(ALGORITHM + " is required and missing from this JVM", e);
        }
    }
}
