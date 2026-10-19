package com.mythicmc.sandboxmc.house.storage;

import module java.base;
import java.util.concurrent.CompletableFuture;

/** Process-wide byte budget, independent of plot count. Only verified immutable records belong here. */
final class ChunkRecordCache {
    record Key(long reader, long offset, int length) { }
    @FunctionalInterface interface Read { byte[] get() throws IOException; }
    private final long budget;
    private final int entries;
    private long bytes;
    private final LinkedHashMap<Key, byte[]> cached = new LinkedHashMap<>(16, .75f, true);
    private final Map<Key, CompletableFuture<byte[]>> loading = new HashMap<>();

    ChunkRecordCache(long budget, int entries) {
        if (budget < 0 || entries < 1) throw new IllegalArgumentException("Invalid cache limit");
        this.budget = budget; this.entries = entries;
    }
    synchronized boolean contains(Key key) { return cached.containsKey(key); }
    synchronized byte[] get(Key key) {
        byte[] value = cached.get(key);
        return value == null ? null : value.clone();
    }
    synchronized void put(Key key, byte[] value) {
        if (value.length > budget) return;
        byte[] old = cached.remove(key);
        if (old != null) bytes -= old.length;
        while (!cached.isEmpty() && (bytes + value.length > budget || cached.size() >= entries)) {
            var first = cached.pollFirstEntry(); bytes -= first.getValue().length;
        }
        cached.put(key, value.clone()); bytes += value.length;
    }
    byte[] read(Key key, Read read) throws IOException {
        CompletableFuture<byte[]> future; boolean owner;
        synchronized (this) {
            byte[] hit = get(key);
            if (hit != null) return hit;
            future = loading.get(key); owner = future == null;
            if (owner) { future = new CompletableFuture<>(); loading.put(key, future); }
        }
        if (owner) {
            try { byte[] value = read.get(); put(key, value); future.complete(value); }
            catch (Throwable error) { future.completeExceptionally(error); }
            finally { synchronized (this) { loading.remove(key, future); } }
        }
        try { return future.get().clone(); }
        catch (InterruptedException error) {
            Thread.currentThread().interrupt(); throw new IOException("Chunk read interrupted", error);
        } catch (java.util.concurrent.ExecutionException error) {
            if (error.getCause() instanceof IOException io) throw io;
            if (error.getCause() instanceof Error fatal) throw fatal;
            if (error.getCause() instanceof RuntimeException runtime) throw runtime;
            throw new IOException("Chunk read failed", error.getCause());
        }
    }
    synchronized long bytes() { return bytes; }
}
