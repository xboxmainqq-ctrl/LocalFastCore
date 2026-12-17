package ru.nexora.network.bedrock;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OutboundDrainBudgetTest {
    @Test
    void enforcesGlobalFrameAndByteCapsPerWindow() {
        OutboundDrainBudget budget = new OutboundDrainBudget(100, 2, 10, 4, 10, 500);

        assertTrue(budget.tryAcquire("player-a", 6, 0));
        assertFalse(budget.tryAcquire("player-a", 5, 1),
                "The global byte budget must not be exceeded");
        assertEquals(1, budget.globalFrames(1));
        assertEquals(6, budget.globalBytes(1));

        assertTrue(budget.tryAcquire("player-a", 4, 100), "A new window resets byte and frame usage");
        assertEquals(1, budget.globalFrames(100));
        assertEquals(4, budget.globalBytes(100));
    }

    @Test
    void rotatesOutboundAdmissionBetweenSessions() {
        OutboundDrainBudget budget = new OutboundDrainBudget(100, 8, 100, 8, 100, 500);

        assertTrue(budget.tryAcquire("player-a", 10, 0));
        assertFalse(budget.tryAcquire("player-b", 10, 1));
        assertTrue(budget.tryAcquire("player-a", 10, 2));
        assertTrue(budget.tryAcquire("player-b", 10, 3),
                "The next session receives the next outbound frame slot");
        assertEquals(3, budget.globalFrames(3));
    }

    @Test
    void perSessionFrameQuotaYieldsToTheNextSession() {
        OutboundDrainBudget budget = new OutboundDrainBudget(100, 8, 100, 1, 100, 500);

        assertTrue(budget.tryAcquire("player-a", 10, 0));
        assertFalse(budget.tryAcquire("player-b", 10, 1));
        assertFalse(budget.tryAcquire("player-a", 10, 2));
        assertTrue(budget.tryAcquire("player-b", 10, 3));
    }

    @Test
    void pausePreservesWindowUsageAndUnregisterRemovesIt() {
        OutboundDrainBudget budget = new OutboundDrainBudget(100, 8, 100, 1, 100, 500);

        assertTrue(budget.tryAcquire("player-a", 10, 0));
        budget.pause("player-a");
        assertFalse(budget.tryAcquire("player-a", 10, 1),
                "Draining and refilling a queue cannot reset the session quota");
        budget.unregister("player-a");
        assertTrue(budget.tryAcquire("player-a", 10, 2),
                "Disconnect removes the previous session's quota state");
    }

    @Test
    void idleSessionDoesNotBlockActiveOutboundQueues() {
        OutboundDrainBudget budget = new OutboundDrainBudget(100, 8, 100, 8, 100, 200);

        assertTrue(budget.tryAcquire("idle-player", 10, 0));
        assertFalse(budget.tryAcquire("active-player", 10, 10));
        assertFalse(budget.tryAcquire("active-player", 10, 190));
        assertTrue(budget.tryAcquire("active-player", 10, 210));
    }

    @Test
    void refreshingSessionMovesItsIdleDeadlineWithoutStaleEviction() {
        OutboundDrainBudget budget = new OutboundDrainBudget(100, 8, 100, 8, 100, 200);

        assertTrue(budget.tryAcquire("idle-player", 10, 0));
        assertFalse(budget.tryAcquire("active-player", 10, 10));
        assertTrue(budget.tryAcquire("idle-player", 10, 150));
        assertTrue(budget.tryAcquire("active-player", 10, 201));

        budget.globalFrames(201);
        assertEquals(2, budget.queuedSessions(),
                "Refreshing a peer must replace, not retain, its old idle deadline");

        budget.globalFrames(351);
        assertEquals(1, budget.queuedSessions(),
                "Only the peer whose refreshed idle deadline expired should be evicted");
    }

    @Test
    void distributesGlobalCapacityAcrossOneHundredTwentyEightSessionsAcrossWindows() {
        int sessionCount = 128;
        OutboundDrainBudget budget = new OutboundDrainBudget(
                50, 64, 64 * 1024, 1, 1024, 500);
        int[] admitted = new int[sessionCount];

        for (int window = 0; window < 2; window++) {
            long now = window * 50L;
            // Each server pump offers every peer one bounded turn. Repeat
            // pumps until the window budget is exhausted; a peer that is not
            // at the rotation head must wait for a later pump.
            for (int pump = 0; pump < sessionCount; pump++) {
                for (int session = 0; session < sessionCount; session++) {
                    String key = "player-" + session;
                    if (budget.tryAcquire(key, 128, now)) {
                        admitted[session]++;
                    }
                }
            }
            assertEquals(64, budget.globalFrames(now),
                    "Each window must stop exactly at the aggregate frame cap");
            assertEquals(64 * 128L, budget.globalBytes(now));
        }

        for (int session = 0; session < sessionCount; session++) {
            assertEquals(1, admitted[session],
                    "Every session must receive one frame before any session receives another");
        }
    }

    @Test
    void rejectsInvalidBudgetsAndFrameSizes() {
        assertThrows(IllegalArgumentException.class,
                () -> new OutboundDrainBudget(0, 1, 1, 1, 1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> new OutboundDrainBudget(10, 1, 1, 1, 1, 9));
        OutboundDrainBudget budget = new OutboundDrainBudget(10, 1, 1, 1, 1, 10);
        assertThrows(IllegalArgumentException.class, () -> budget.tryAcquire("player", 0, 0));
    }
}
