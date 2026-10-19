package com.mythicmc.sandboxmc.build.blockchange;

import net.minestom.server.MinecraftServer;
import net.minestom.server.instance.ChunkLoader;
import net.minestom.server.instance.InstanceContainer;
import net.minestom.server.world.DimensionType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Bulk edits used to call {@code chunk.sendChunk()} per touched chunk per tick, flooding the player's non-deduplicating
 * chunk queue so the client rendered stale chunks and terrain streaming stalled. {@link ChunkResends} must collapse
 * repeats, cap a flush at its per-tick budget, and mute a just-resent chunk for a few ticks while still resending
 * everything dirty.
 */
class ChunkResendCoalescingTest {

    private static final int BUDGET = 8;      // ChunkResends.MAX_CHUNKS_PER_FLUSH
    private static final int COOLDOWN = 4;    // ChunkResends.MIN_TICKS_BETWEEN_RESENDS

    @BeforeAll
    static void init() {
        try {
            MinecraftServer.init();
        } catch (IllegalStateException ignored) {
        }
    }

    private static InstanceContainer instance(int chunks) throws Exception {
        InstanceContainer instance = new InstanceContainer(UUID.randomUUID(), DimensionType.OVERWORLD,
                (ChunkLoader) null);
        MinecraftServer.getInstanceManager().registerInstance(instance);
        for (int cx = 0; cx < chunks; cx++) {
            instance.loadChunk(cx, 0).get(30, TimeUnit.SECONDS);
        }
        return instance;
    }

    @Test
    void repeatedMarksOfOneChunkCollapseToASingleResend() throws Exception {
        InstanceContainer instance = instance(1);
        for (int i = 0; i < 50; i++) {
            ChunkResends.mark(instance, 0, 0);
        }
        assertEquals(1, ChunkResends.flush(), "50 marks of the same chunk are one resend, not 50");
        assertEquals(0, ChunkResends.flush(), "and nothing is left over");
    }

    @Test
    void aFlushNeverExceedsItsBudgetAndStillDrainsEverything() throws Exception {
        int chunks = BUDGET + 4;
        InstanceContainer instance = instance(chunks);
        for (int cx = 0; cx < chunks; cx++) {
            ChunkResends.mark(instance, cx, 0);
        }

        assertEquals(BUDGET, ChunkResends.flush(), "the first flush is capped at the per-tick budget");
        assertEquals(chunks - BUDGET, ChunkResends.flush(), "the rest go out on the next flush");
        assertEquals(0, ChunkResends.flush(), "nothing is dropped and nothing is sent twice");
    }

    @Test
    void aChunkStaysMutedBrieflyAfterAResendButIsNeverDropped() throws Exception {
        InstanceContainer instance = instance(1);
        ChunkResends.mark(instance, 0, 0);
        assertEquals(1, ChunkResends.flush());

        // A long job keeps editing the same chunk every tick; those marks must not resend it every tick.
        int sent = 0;
        for (int i = 0; i < COOLDOWN - 1; i++) {
            ChunkResends.mark(instance, 0, 0);
            sent += ChunkResends.flush();
        }
        assertEquals(0, sent, "the chunk is muted while it is cooling down");

        // ...but the edit is still pending, so it does go out once the mute expires.
        int total = 0;
        for (int i = 0; i < COOLDOWN + 1 && total == 0; i++) {
            total += ChunkResends.flush();
        }
        assertTrue(total > 0, "a muted chunk stays dirty and is resent once the cooldown passes");
    }
}
