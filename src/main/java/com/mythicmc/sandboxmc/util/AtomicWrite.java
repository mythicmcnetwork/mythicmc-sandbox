package com.mythicmc.sandboxmc.util;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The one way this server writes a file it keeps: temp sibling then move, so a crash never leaves a truncated file that load() would read as empty.
 */
public final class AtomicWrite {

    private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "sandbox-save-io");
        thread.setDaemon(true);
        return thread;
    });
    private static final ThreadLocal<List<CompletableFuture<Void>>> DEFERRED = new ThreadLocal<>();
    private static final Set<Path> FAILED = ConcurrentHashMap.newKeySet();

    /**
     * Captures immutable bytes on the caller's thread and writes them in submission order off-thread.
     * Callers must include the future in their save/backup barrier.
     */
    public static CompletableFuture<Void> async(Runnable capture) {
        List<CompletableFuture<Void>> parent = DEFERRED.get();
        List<CompletableFuture<Void>> writes = new ArrayList<>();
        DEFERRED.set(writes);
        try {
            capture.run();
        } catch (Throwable failure) {
            writes.add(CompletableFuture.failedFuture(failure));
        } finally {
            if (parent == null) DEFERRED.remove();
            else DEFERRED.set(parent);
        }
        CompletableFuture<Void> result = CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
        if (parent != null) parent.add(result);
        return result;
    }

    /** Drain captured writes before final shutdown writes or moving a house's files. */
    public static void drain() {
        CompletableFuture.runAsync(() -> { }, IO).join();
    }

    /** A failed deferred write must not let a store's optimistic fingerprint skip the next retry. */
    public static boolean isCurrent(Path file) {
        return !FAILED.contains(file.toAbsolutePath().normalize()) && Files.exists(file);
    }

    private static volatile boolean strictFailures;
    /** Once enabled, failIfStrict rethrows store failures its callers would otherwise only log. */
    public static void enableStrictFailures() { strictFailures=true; }
    public static void failIfStrict(Throwable failure) {
        if (strictFailures) throw new IllegalStateException("Persistent store operation failed",failure);
    }

    private AtomicWrite() {
    }

    public static void writeString(Path file, String content) throws IOException {
        write(file, content.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    public static void write(Path file, byte[] content) throws IOException {
        Path target = file.toAbsolutePath().normalize();
        byte[] snapshot = content.clone();
        CompletableFuture<Void> write = CompletableFuture.runAsync(() -> {
            try {
                if (Files.isRegularFile(target) && Files.size(target) == snapshot.length
                        && Arrays.equals(Files.readAllBytes(target), snapshot)) {
                    FAILED.remove(target);
                    return;
                }
                IOException last = null;
                for (int attempt = 0; attempt < Saves.ATTEMPTS; attempt++) {
                    try {
                        writeNow(target, snapshot);
                        FAILED.remove(target);
                        return;
                    } catch (IOException error) { last = error; }
                }
                throw last;
            } catch (IOException | RuntimeException failure) {
                FAILED.add(target);
                throw new CompletionException(new IOException("Failed to write " + target, failure));
            }
        }, IO);
        List<CompletableFuture<Void>> deferred = DEFERRED.get();
        if (deferred != null) {
            deferred.add(write);
            return;
        }
        try {
            write.join();
        } catch (CompletionException failure) {
            if (failure.getCause() instanceof IOException io) throw io;
            throw new IOException("Failed to write " + target, failure.getCause());
        }
    }

    private static void writeNow(Path file, byte[] content) throws IOException {
        Path parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.write(temp, content);
            try {
                Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                // Some filesystems (across a mount boundary) refuse an atomic move; a plain replace still beats truncating.
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            try {
                Files.deleteIfExists(temp);
            } catch (IOException suppressed) {
                e.addSuppressed(suppressed);
            }
            throw e;
        }
    }
}
