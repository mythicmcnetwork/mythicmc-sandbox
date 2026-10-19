package com.mythicmc.sandboxmc.engine.stat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class StatRankingTest {
    @Test void sharesRankingUntilRelevantValuesChange(@TempDir Path dir) {
        StatStore store = new StatStore(dir);
        UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        store.setPlayer(a, "house", "coins", 2);
        store.setPlayer(b, "house", "coins", 1);
        var first = store.topPlayers("house", "coins", 0);
        assertSame(first, store.topPlayers("house", "coins", 0));
        store.setGlobal("house", "coins", 100);
        store.setPlayer(a, "house", "other", 7);
        store.setPlayer(a, "house", "coins", 2);
        assertSame(first, store.topPlayers("house", "coins", 0));
        store.setPlayer(b, "house", "coins", 3);
        assertEquals(b, store.topPlayers("house", "coins", 1).getFirst().getKey());
        assertEquals(a, first.getFirst().getKey(), "previous snapshots stay stable");
        assertThrows(UnsupportedOperationException.class, () -> first.getFirst().setValue(99.0));
        assertThrows(UnsupportedOperationException.class, first::clear);
    }

    @Test void deletionAndSlotReuseDiscardCachedRankings(@TempDir Path dir) throws Exception {
        StatStore store = new StatStore(dir);
        UUID player = UUID.randomUUID();
        store.setPlayer(player, "old", "coins", 2);
        store.setPlayer(player, "other", "coins", 8);
        store.topPlayers("old", "coins", 0);
        store.deleteKey("old", "coins");
        assertTrue(store.topPlayers("old", "coins", 0).isEmpty());
        store.setPlayer(player, "old", "coins", 9);
        store.topPlayers("old", "coins", 0);
        store.saveAll();
        assertFalse(Files.readString(store.file("old")).contains("rankings"));
        store.forget("old");
        Files.delete(store.file("old"));
        assertTrue(store.topPlayers("old", "coins", 0).isEmpty());
        assertEquals(8.0, store.topPlayers("other", "coins", 1).getFirst().getValue());
        assertTrue(store.topPlayers(null, "coins", 1).isEmpty());
    }
}
