package ru.nexora.world;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.*;

class WorldChunkSaveServiceTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void shutdownDrainsEveryAcceptedSaveBeforeReturning() throws Exception {
        WorldStorage storage = new WorldStorage(temporaryDirectory, "NEXORA");
        WorldChunkSaveService service = new WorldChunkSaveService(storage, 1, 16);
        List<WorldChunk> chunks = new ArrayList<>();
        List<CompletableFuture<Void>> saves = new ArrayList<>();

        for (int index = 0; index < 12; index++) {
            WorldChunk chunk = new WorldChunk(index, -index);
            chunk.setBlock(1, 70, 1, BlockType.DIAMOND_BLOCK);
            chunks.add(chunk);
            saves.add(service.request(chunk));
        }

        service.close();
        service.close();

        for (int index = 0; index < saves.size(); index++) {
            saves.get(index).join();
            WorldChunk restored = storage.loadChunk(index, -index).orElseThrow();
            assertEquals(BlockType.DIAMOND_BLOCK, restored.getBlock(1, 70, 1));
            assertFalse(chunks.get(index).isDirty());
        }
        assertEquals(0, service.inFlightSaves());
        assertEquals(0, service.queuedSaves());
        assertEquals(0, service.activeWorkers());
    }

    @Test
    void coalescesConcurrentRequestsForTheSameChunk() throws Exception {
        WorldStorage storage = new WorldStorage(temporaryDirectory, "NEXORA");
        WorldChunkSaveService service = new WorldChunkSaveService(storage, 1, 4);
        WorldChunk chunk = new WorldChunk(3, 7);
        chunk.setBlock(0, 64, 0, BlockType.STONE);
        try {
            CompletableFuture<Void> first = service.request(chunk);
            CompletableFuture<Void> second = service.request(chunk);
            assertSame(first, second);
            first.join();
            assertFalse(chunk.isDirty());
        } finally {
            service.close();
        }
    }

    @Test
    void savesLatestRevisionWhenChunkChangesDuringAnAcceptedWrite() throws Exception {
        WorldStorage storage = new WorldStorage(temporaryDirectory, "NEXORA");
        WorldChunkSaveService service = new WorldChunkSaveService(storage, 1, 8);
        WorldChunk chunk = new WorldChunk(11, -6);
        chunk.setBlock(4, 70, 4, BlockType.STONE);
        try {
            CompletableFuture<Void> first = service.request(chunk);
            Thread editor = new Thread(() -> {
                for (int index = 0; index < 2_000; index++) {
                    chunk.setBlock(4, 70, 4,
                            (index & 1) == 0 ? BlockType.DIRT : BlockType.COBBLESTONE);
                }
                chunk.setBlock(4, 70, 4, BlockType.EMERALD_BLOCK);
            }, "nexora-test-chunk-editor");
            editor.start();
            editor.join();

            // If the first write is still running this coalesces with it; otherwise
            // it schedules a fresh write for the newer revision.
            service.request(chunk).join();
            first.join();

            WorldChunk restored = storage.loadChunk(11, -6).orElseThrow();
            assertEquals(BlockType.EMERALD_BLOCK, restored.getBlock(4, 70, 4));
            assertFalse(chunk.isDirty(), "The newest revision must be marked persisted");
        } finally {
            service.close();
        }
    }

    @Test
    void forcedShutdownCompletesRunningSaveFutureWhenWorkerCannotBeInterrupted() throws Exception {
        WorldStorage storage = new WorldStorage(temporaryDirectory, "NEXORA");
        WorldChunkSaveService service = new WorldChunkSaveService(storage, 1, 4);
        WorldChunk chunk = new WorldChunk(19, -23);
        chunk.setBlock(1, 70, 1, BlockType.GOLD_BLOCK);
        WorldChunk queuedChunk = new WorldChunk(20, -23);
        queuedChunk.setBlock(1, 70, 1, BlockType.IRON_BLOCK);
        CompletableFuture<Void> pending;
        CompletableFuture<Void> queued;
        Thread closer = new Thread(() -> {
            try {
                service.close();
            } catch (CompletionException expected) {
                // close() reports the deliberate interruption after failing pending work.
            }
        }, "nexora-test-save-close");

        synchronized (chunk) {
            pending = service.request(chunk);
            long workerDeadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(2);
            while (service.activeWorkers() == 0 && System.nanoTime() < workerDeadline) {
                Thread.sleep(1);
            }
            assertEquals(1, service.activeWorkers(),
                    "the save worker should be blocked acquiring the chunk snapshot");
            queued = service.request(queuedChunk);
            assertEquals(1, service.queuedSaves(),
                    "a second accepted save should remain queued behind the blocked worker");
            closer.start();

            long closeDeadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(2);
            while (closer.getState() != Thread.State.TIMED_WAITING
                    && System.nanoTime() < closeDeadline) {
                Thread.sleep(1);
            }
            assertEquals(Thread.State.TIMED_WAITING, closer.getState(),
                    "close() should be waiting for the active save");
            closer.interrupt();

            long completionDeadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(2);
            while (!pending.isCompletedExceptionally() && System.nanoTime() < completionDeadline) {
                Thread.sleep(1);
            }
            assertTrue(pending.isCompletedExceptionally(),
                    "running save futures must not remain pending after forced shutdown");
            assertTrue(queued.isCompletedExceptionally(),
                    "queued save futures discarded by shutdownNow must also be completed");
            assertEquals(0, service.inFlightSaves());
            assertEquals(0, service.queuedSaves());
        }

        closer.join(7_000);
        assertFalse(closer.isAlive());
    }

    @Test
    void rejectsNewDirtySaveRequestsAfterShutdownWithoutMarkingThemPersisted() throws Exception {
        WorldStorage storage = new WorldStorage(temporaryDirectory, "NEXORA");
        WorldChunkSaveService service = new WorldChunkSaveService(storage, 1, 4);
        service.close();

        WorldChunk chunk = new WorldChunk(8, 9);
        chunk.setBlock(2, 65, 2, BlockType.GOLD_BLOCK);
        CompletableFuture<Void> rejected = service.request(chunk);

        assertThrows(CompletionException.class, rejected::join);
        assertTrue(chunk.isDirty());
        assertEquals(0, service.inFlightSaves());
    }
}
