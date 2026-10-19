package com.mythicmc.sandboxmc.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AtomicWriteTest {

    @Test
    void capturesBytesWithoutWaitingAndOrdersLaterSynchronousWrites(@TempDir Path dir) throws Exception {
        var field = AtomicWrite.class.getDeclaredField("IO");
        field.setAccessible(true);
        var io = (java.util.concurrent.ExecutorService) field.get(null);
        var release = new java.util.concurrent.CountDownLatch(1);
        var entered = new java.util.concurrent.CountDownLatch(1);
        io.execute(() -> {
            entered.countDown();
            try { release.await(); }
            catch (InterruptedException error) { Thread.currentThread().interrupt(); }
        });
        Path file = dir.resolve("state.json");
        byte[] bytes = "snapshot".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        java.util.concurrent.CompletableFuture<Void> save;
        try {
            assertTrue(entered.await(5, java.util.concurrent.TimeUnit.SECONDS));
            save = AtomicWrite.async(() -> {
                try { AtomicWrite.write(file, bytes); }
                catch (IOException error) { throw new java.io.UncheckedIOException(error); }
            });
            bytes[0] = 'X';
            assertFalse(save.isDone(), "capture must return while disk is blocked");
            assertFalse(Files.exists(file));
        } finally { release.countDown(); }
        save.get(5, java.util.concurrent.TimeUnit.SECONDS);
        assertEquals("snapshot", Files.readString(file));
        AtomicWrite.async(() -> {
            try { AtomicWrite.writeString(file, "older"); }
            catch (IOException error) { throw new java.io.UncheckedIOException(error); }
        });
        AtomicWrite.writeString(file, "newer");
        AtomicWrite.drain();
        assertEquals("newer", Files.readString(file));
    }

    @Test
    void failedAsyncWriteIsReportedAndCanBeRetried(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("blocked");
        Files.createDirectories(file.resolve("child"));
        var save = AtomicWrite.async(() -> {
            try { AtomicWrite.writeString(file, "new"); }
            catch (IOException error) { throw new java.io.UncheckedIOException(error); }
        });
        assertThrows(java.util.concurrent.CompletionException.class, save::join);
        assertFalse(AtomicWrite.isCurrent(file));
        Files.delete(file.resolve("child")); Files.delete(file);
        AtomicWrite.writeString(file, "new");
        assertTrue(AtomicWrite.isCurrent(file));
        assertEquals("new", Files.readString(file));
    }

    @Test
    void identicalBytesSkipReplacementButExternalEditsAreRepaired(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("state.json");
        AtomicWrite.writeString(file, "same");
        var oldTime = java.nio.file.attribute.FileTime.fromMillis(1_000_000);
        Files.setLastModifiedTime(file, oldTime);
        AtomicWrite.writeString(file, "same");
        assertEquals(oldTime, Files.getLastModifiedTime(file));
        Files.writeString(file, "edit");
        AtomicWrite.writeString(file, "same");
        assertEquals("same", Files.readString(file));
    }

    @Test
    void nestedCapturesAndFailuresStillDrainOtherWrites(@TempDir Path dir) throws Exception {
        Path good = dir.resolve("good");
        var all = AtomicWrite.async(() -> {
            AtomicWrite.async(() -> {
                try { AtomicWrite.writeString(good, "saved"); }
                catch (IOException error) { throw new java.io.UncheckedIOException(error); }
            });
            throw new IllegalStateException("capture failed");
        });
        assertThrows(java.util.concurrent.CompletionException.class, all::join);
        assertEquals("saved", Files.readString(good));
        AtomicWrite.writeString(good, "normal");
        assertEquals("normal", Files.readString(good), "capture scope must not leak to later calls");
    }

    @Test
    void writesNewFileAndCreatesParents(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("nested").resolve("deeper").resolve("data.json");
        AtomicWrite.writeString(file, "{\"stars\":7}");
        assertEquals("{\"stars\":7}", Files.readString(file));
    }

    @Test
    void replacesExistingContentWholesale(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("data.json");
        AtomicWrite.writeString(file, "old and long content");
        AtomicWrite.writeString(file, "new");
        assertEquals("new", Files.readString(file));
    }

    @Test
    void leavesNoTempFileBehindOnSuccess(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("data.json");
        AtomicWrite.writeString(file, "content");
        try (Stream<Path> entries = Files.list(dir)) {
            assertEquals(1, entries.count(), "only the target file should remain");
        }
    }

    /** A write that cannot complete must leave the previous file intact. Simulated by making the target a directory. */
    @Test
    void failedWriteLeavesPreviousContentIntactAndCleansUpTemp(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("data.json");
        AtomicWrite.writeString(file, "precious");

        Path blocker = dir.resolve("blocked");
        Files.createDirectories(blocker.resolve("child"));
        assertThrows(IOException.class, () -> AtomicWrite.writeString(blocker, "anything"));

        assertEquals("precious", Files.readString(file), "unrelated file untouched");
        assertFalse(Files.exists(blocker.resolveSibling(blocker.getFileName() + ".tmp")),
                "temp file must not survive a failed write");
        assertTrue(Files.isDirectory(blocker), "the blocker was not clobbered");
    }
}
