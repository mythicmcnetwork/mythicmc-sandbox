package com.mythicmc.sandboxmc.particle;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ParticleBudgetTest {
    @Test void manyEmittersShareOneBurstAndRefillOverTime() {
        ParticleBudget budget = new ParticleBudget(0);
        assertEquals(48, budget.take(48, 0));
        assertEquals(48, budget.take(48, 0));
        assertEquals(24, budget.take(48, 0));
        assertEquals(0, budget.take(48, 0));
        assertEquals(60, budget.take(100, 50_000_000));
        assertEquals(60, budget.take(100, 100_000_000));
        assertEquals(120, budget.take(10000, 10_000_000_000L), "idle viewers cannot bank an unlimited burst");
    }

    @Test void continuousLoadCannotExceedRatePlusInitialBurst() {
        ParticleBudget budget = new ParticleBudget(0);
        int packets = 0;
        for (int i = 0; i < 1000; i++) packets += budget.take(48, i * 1_000_000L);
        assertTrue(packets <= ParticleBudget.BURST + ParticleBudget.PACKETS_PER_SECOND);
        assertTrue(packets > ParticleBudget.PACKETS_PER_SECOND);
    }

    @Test void viewersAreIndependentAndClockCannotMoveBackward() {
        ParticleBudget a = new ParticleBudget(100_000_000), b = new ParticleBudget(100_000_000);
        assertEquals(120, a.take(120, 100_000_000));
        assertEquals(0, a.take(1, 0));
        assertEquals(0, a.take(1, 100_000_000));
        assertEquals(48, b.take(48, 100_000_000));
    }
}
