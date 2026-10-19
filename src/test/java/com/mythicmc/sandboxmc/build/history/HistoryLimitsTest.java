package com.mythicmc.sandboxmc.build.history;

import com.mythicmc.sandboxmc.build.history.results.ChangeResult;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HistoryLimitsTest {

    // A tiny Change whose reported byte size and id we control. undo/redo/getType are never
    // reached by applyLimits, so they return null. The id lets us assert which records survived.
    private record FakeChange(int id, long bytes) implements Change {
        @Override
        public ChangeType getType() {
            return null;
        }

        @Override
        public ChangeResult undo(ChangeContext ctx) {
            return null;
        }

        @Override
        public ChangeResult redo(ChangeContext ctx) {
            return null;
        }

        @Override
        public long sizeInBytes() {
            return bytes;
        }
    }

    private static ChangeRecord record(int id, long bytes) {
        ChangeMeta meta = new ChangeMeta(null, "", Component.empty(), null, 1.0);
        return new ChangeRecord(0, 0, UUID.nameUUIDFromBytes(new byte[]{(byte) id}), meta, new FakeChange(id, bytes));
    }

    private static long totalBytes(History history) {
        long total = 0;
        for (ChangeRecord r : history.getPast()) {
            total += r.change().sizeInBytes();
        }
        return total;
    }

    @Test
    void capsAtRecordsLimit() {
        History history = History.createEmpty();
        for (int i = 0; i < History.RECORDS_LIMIT + 10; i++) {
            history.add(record(i, 1));
        }

        assertEquals(History.RECORDS_LIMIT, history.getPast().size());

        int firstSurvivingId = ((FakeChange) history.getPast().getFirst().change()).id();
        assertEquals(10, firstSurvivingId);
    }

    @Test
    void exactlyRecordsLimitIsKept() {
        History history = History.createEmpty();
        for (int i = 0; i < History.RECORDS_LIMIT; i++) {
            history.add(record(i, 1));
        }
        assertEquals(History.RECORDS_LIMIT, history.getPast().size());
        assertEquals(0, ((FakeChange) history.getPast().getFirst().change()).id());
    }

    @Test
    void evictsOldestUntilUnderByteBudget() {
        History history = History.createEmpty();

        long perRecord = History.BYTES_LIMIT / 4;
        for (int i = 0; i < 20; i++) {
            history.add(record(i, perRecord));
        }

        assertTrue(totalBytes(history) <= History.BYTES_LIMIT,
                "total retained bytes must be within the budget");
        assertTrue(history.getPast().size() < History.RECORDS_LIMIT,
                "byte budget should evict before the record count limit");

        int firstSurvivingId = ((FakeChange) history.getPast().getFirst().change()).id();
        int lastSurvivingId = ((FakeChange) history.getPast().getLast().change()).id();
        assertEquals(19, lastSurvivingId);
        assertTrue(firstSurvivingId > 0, "oldest records should have been evicted");
    }

    @Test
    void singleHugeRecordIsRetained() {
        History history = History.createEmpty();

        history.add(record(0, History.BYTES_LIMIT * 4));

        // Even though this one record alone blows the budget, it must not be evicted to empty,
        // otherwise a single huge edit would be un-undoable.
        assertEquals(1, history.getPast().size());
        assertEquals(0, ((FakeChange) history.getPast().getFirst().change()).id());
    }
}
