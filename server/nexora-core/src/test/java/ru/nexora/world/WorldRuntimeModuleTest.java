package ru.nexora.world;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class WorldRuntimeModuleTest {
    @Test
    void closesOwnedServicesAndPerformsFinalWorldAndPlayerSave() throws Exception {
        World world = new World("NEXORA", 1L, new FlatWorldGenerator());
        AtomicInteger playerSaves = new AtomicInteger();
        WorldRuntimeModule runtime = new WorldRuntimeModule(
                world,
                Duration.ofHours(1),
                ignored -> fail(ignored),
                playerSaves::incrementAndGet,
                ignored -> {},
                ignored -> fail(ignored),
                ignored -> {});

        assertEquals(1, runtime.registeredTickTasks());
        assertEquals(1, runtime.registeredPersistenceTasks());
        assertEquals(1, runtime.tickStats().registeredTasks());
        assertEquals(1, runtime.persistenceStats().registeredTasks());
        assertEquals(0, runtime.persistenceStats().failedRuns());
        assertEquals(0, runtime.autosaveStats().attempts());

        runtime.close();
        runtime.close();

        assertTrue(runtime.isClosed());
        assertEquals(1, playerSaves.get());
        assertEquals(1, runtime.autosaveStats().attempts());
        assertEquals(1, runtime.autosaveStats().successfulSaves());
        assertEquals(0, runtime.autosaveStats().failedSaves());
        assertThrows(IllegalStateException.class, runtime::saveNow);
    }

    @Test
    void runsOnlinePlayerLeaseHeartbeatOnIsolatedMonitoringLane() throws Exception {
        World world = new World("NEXORA", 1L, new FlatWorldGenerator());
        java.util.concurrent.CountDownLatch heartbeat = new java.util.concurrent.CountDownLatch(1);
        WorldRuntimeModule runtime = new WorldRuntimeModule(
                world,
                Duration.ofHours(1),
                ignored -> fail(ignored),
                () -> {},
                heartbeat::countDown,
                ignored -> fail(ignored),
                ignored -> {},
                ignored -> fail(ignored),
                ignored -> {});

        assertEquals(1, runtime.registeredLeaseHeartbeatTasks());
        assertTrue(heartbeat.await(3, java.util.concurrent.TimeUnit.SECONDS),
                "Lease heartbeat must run even when no client packet arrives");

        runtime.close();
        assertEquals(0, runtime.registeredLeaseHeartbeatTasks());
    }

    @Test
    void runsWorldSimulationOnIndependentFixedDelayTickAndSurvivesCallbackFailure() throws Exception {
        World world = new World("NEXORA", 1L, new FlatWorldGenerator());
        java.util.concurrent.CountDownLatch ticks = new java.util.concurrent.CountDownLatch(2);
        AtomicInteger invocations = new AtomicInteger();
        AtomicInteger failures = new AtomicInteger();
        WorldRuntimeModule runtime = new WorldRuntimeModule(
                world,
                Duration.ofHours(1),
                ignored -> fail(ignored),
                () -> {},
                null,
                null,
                ignored -> {},
                ignored -> {
                    failures.incrementAndGet();
                    throw new IllegalStateException("simulated diagnostics failure");
                },
                ignored -> {},
                () -> {
                    int invocation = invocations.incrementAndGet();
                    ticks.countDown();
                    if (invocation == 1) throw new IllegalStateException("simulated world tick failure");
                });

        try {
            assertEquals(2, runtime.registeredTickTasks());
            assertTrue(ticks.await(3, java.util.concurrent.TimeUnit.SECONDS),
                    "World simulation must tick without waiting for player input packets");
            assertTrue(invocations.get() >= 2, "A failed callback must not cancel future world ticks");
            assertTrue(failures.get() >= 1, "World tick failures must be reported");
        } finally {
            runtime.close();
        }
    }

    @Test
    void reportsFinalPlayerSaveFailure() throws Exception {
        World world = new World("NEXORA", 1L, new FlatWorldGenerator());
        AtomicInteger playerSaves = new AtomicInteger();
        WorldRuntimeModule runtime = new WorldRuntimeModule(
                world,
                Duration.ofHours(1),
                ignored -> {},
                () -> {
                    playerSaves.incrementAndGet();
                    throw new IOException("player persistence failed");
                },
                ignored -> {},
                ignored -> {},
                ignored -> {});

        IOException failure = assertThrows(IOException.class, runtime::close);

        assertTrue(runtime.isClosed());
        assertEquals(1, playerSaves.get());
        assertTrue(failure.getMessage().contains("player persistence failed"));
    }

    @Test
    void rejectsMissingDependencies() {
        assertThrows(NullPointerException.class, () -> new WorldRuntimeModule(
                null, Duration.ofHours(1), ignored -> {}, () -> {}, ignored -> {},
                ignored -> {}, ignored -> {}));
    }
}
