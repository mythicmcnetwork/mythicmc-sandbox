package com.mythicmc.sandboxmc.presence;

import net.minestom.server.timer.Scheduler;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class PresenceUpdateBatchTest {
    @Test void simultaneousGlobalRankAndWorldRequestsRenderEachSessionOnce() {
        Scheduler scheduler = Scheduler.newScheduler();
        List<Object> online = List.of(new Object(), new Object());
        Map<Object, Integer> rendered = new IdentityHashMap<>();
        PresenceUpdateBatch<Object> batch = new PresenceUpdateBatch<>(scheduler::scheduleNextTick,
                () -> online, online::contains, (session, flags) -> {
                    assertNull(rendered.put(session, flags), "a session must not render twice in one tick");
                });
        for (int i = 0; i < 100; i++) {
            batch.requestAll();
            batch.request(online.getFirst(), PresenceUpdateBatch.TAB | PresenceUpdateBatch.BOARD);
            batch.request(online.getFirst(), PresenceUpdateBatch.TAB);
        }
        assertTrue(rendered.isEmpty(), "immediate add remains the caller's synchronous responsibility");
        scheduler.processTick();
        assertEquals(2, rendered.size());
        assertEquals(PresenceUpdateBatch.TAB | PresenceUpdateBatch.BOARD | PresenceUpdateBatch.HEADER,
                rendered.get(online.getFirst()));
        assertEquals(PresenceUpdateBatch.BOARD | PresenceUpdateBatch.HEADER, rendered.get(online.getLast()));
    }

    @Test void staleEqualSessionCannotConsumeReplacementUpdates() {
        record Session(String uuid) { }
        Session old = new Session("same-player"), replacement = new Session("same-player");
        assertEquals(old, replacement); // Intentionally equal values but distinct session identities.
        Scheduler scheduler = Scheduler.newScheduler();
        List<Session> delivered = new ArrayList<>();
        PresenceUpdateBatch<Session> batch = new PresenceUpdateBatch<>(scheduler::scheduleNextTick,
                () -> List.of(replacement), session -> session == replacement,
                (session, flags) -> {
                    delivered.add(session);
                    assertEquals(PresenceUpdateBatch.TAB, flags);
                });
        batch.request(old, PresenceUpdateBatch.BOARD);
        batch.request(replacement, PresenceUpdateBatch.TAB);
        scheduler.processTick();
        assertEquals(1, delivered.size());
        assertSame(replacement, delivered.getFirst());
    }

    @Test void contextOnlyRequestDoesNotRefreshUnrelatedBoardsOrPlayers() {
        Object player = new Object(), other = new Object();
        Scheduler scheduler = Scheduler.newScheduler();
        List<Integer> rendered = new ArrayList<>();
        PresenceUpdateBatch<Object> batch = new PresenceUpdateBatch<>(scheduler::scheduleNextTick,
                () -> List.of(player, other), session -> true, (session, flags) -> {
                    assertSame(player, session);
                    rendered.add(flags);
                });
        batch.request(player, PresenceUpdateBatch.TAB);
        scheduler.processTick();
        assertEquals(List.of(PresenceUpdateBatch.TAB), rendered);
    }

    @Test void rankCompletionDuringRenderingRunsNextTickAndIsNotLost() {
        Object player = new Object();
        Scheduler scheduler = Scheduler.newScheduler();
        List<Integer> rendered = new ArrayList<>();
        List<PresenceUpdateBatch<Object>> holder = new ArrayList<>();
        holder.add(new PresenceUpdateBatch<>(scheduler::scheduleNextTick, () -> List.of(player),
                session -> true, (session, flags) -> {
                    rendered.add(flags);
                    if (rendered.size() == 1) holder.getFirst().request(player,
                            PresenceUpdateBatch.TAB | PresenceUpdateBatch.BOARD);
                }));
        holder.getFirst().requestAll();
        scheduler.processTick();
        assertEquals(List.of(PresenceUpdateBatch.HEADER | PresenceUpdateBatch.BOARD), rendered);
        scheduler.processTick();
        assertEquals(List.of(PresenceUpdateBatch.HEADER | PresenceUpdateBatch.BOARD,
                PresenceUpdateBatch.TAB | PresenceUpdateBatch.BOARD), rendered);
    }

    @Test void shutdownDiscardsPendingAndLateAsyncRankCallbacks() {
        Object player = new Object();
        Scheduler scheduler = Scheduler.newScheduler();
        AtomicInteger rendered = new AtomicInteger();
        PresenceUpdateBatch<Object> batch = new PresenceUpdateBatch<>(scheduler::scheduleNextTick,
                () -> List.of(player), session -> true, (session, flags) -> rendered.incrementAndGet());
        batch.requestAll();
        batch.request(player, PresenceUpdateBatch.TAB);
        batch.close();
        batch.request(player, PresenceUpdateBatch.TAB | PresenceUpdateBatch.BOARD);
        scheduler.processTick();
        assertEquals(0, rendered.get());
    }
}
