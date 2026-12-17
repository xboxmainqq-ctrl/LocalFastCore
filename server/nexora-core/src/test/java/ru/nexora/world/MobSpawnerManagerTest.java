package ru.nexora.world;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.io.IOException;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class MobSpawnerManagerTest {
    private World createWorld() {
        World world = new World("mob-spawner-test", 0L, new FlatWorldGenerator());
        for (int chunkX = -1; chunkX <= 1; chunkX++) {
            for (int chunkZ = -1; chunkZ <= 1; chunkZ++) world.getChunk(chunkX, chunkZ);
        }
        world.setBlock(0, 65, 0, BlockType.SPAWNER);
        return world;
    }

    @Test
    void spawnerWaitsForDelayAndRequiresNearbyPlayer() {
        World world = createWorld();
        MobSpawnerManager manager = world.mobSpawners();
        assertTrue(manager.register(0, 65, 0, 0));
        AtomicInteger spawned = new AtomicInteger();
        long baseTick = manager.snapshot().get(0).nextSpawnTick()
                - MobSpawnerState.DEFAULT_DELAY_TICKS;

        var inactive = manager.tick(world, baseTick + 100,
                List.of(new MobSpawnerManager.PlayerPosition(100, 65, 100)),
                request -> { spawned.incrementAndGet(); return true; });
        assertEquals(0, inactive.activeSpawners());
        assertEquals(0, spawned.get());
        assertEquals(baseTick + 300, manager.snapshot().get(0).nextSpawnTick());

        var early = manager.tick(world, baseTick + 200,
                List.of(new MobSpawnerManager.PlayerPosition(0.5, 65, 0.5)),
                request -> { spawned.incrementAndGet(); return true; });
        assertEquals(0, early.spawned());

        var due = manager.tick(world, baseTick + 300,
                List.of(new MobSpawnerManager.PlayerPosition(0.5, 65, 0.5)),
                request -> { spawned.incrementAndGet(); return true; });
        assertTrue(due.spawned() > 0);
        assertEquals(due.spawned(), spawned.get());
    }

    @Test
    void inactiveCountdownPausesAcrossElapsedServerTicks() {
        World world = createWorld();
        MobSpawnerManager manager = new MobSpawnerManager();
        assertTrue(manager.register(0, 65, 0, 0));

        manager.tick(world, 0, List.of(), request -> true);
        manager.tick(world, 1, List.of(), request -> true);
        manager.tick(world, 100, List.of(), request -> true);
        assertEquals(300, manager.snapshot().get(0).nextSpawnTick());

        var early = manager.tick(world, 299,
                List.of(new MobSpawnerManager.PlayerPosition(0.5, 65, 0.5)), request -> true);
        assertEquals(0, early.spawned());
        var due = manager.tick(world, 300,
                List.of(new MobSpawnerManager.PlayerPosition(0.5, 65, 0.5)), request -> true);
        assertTrue(due.spawned() > 0);
    }

    @Test
    void indexedPlayerActivationFindsPlayersAcrossChunkBoundaries() {
        World world = createWorld();
        world.setBlock(15, 65, 0, BlockType.SPAWNER);
        MobSpawnerManager manager = new MobSpawnerManager();
        assertTrue(manager.register(15, 65, 0, 0));
        // Enough spawners to make building the player index cheaper than repeated scans.
        assertTrue(manager.register(128, 65, 0, 0));
        assertTrue(manager.register(256, 65, 0, 0));
        assertTrue(manager.register(384, 65, 0, 0));
        List<MobSpawnerManager.PlayerPosition> players = new java.util.ArrayList<>();
        for (int i = 0; i < 16; i++) {
            players.add(new MobSpawnerManager.PlayerPosition(100 + i * 16, 65, 100));
        }
        // Exactly 16 blocks from the spawner center, in the adjacent chunk.
        players.add(new MobSpawnerManager.PlayerPosition(31.5, 65.5, 0.5));

        var result = manager.tick(world, 1, players, request -> false);

        assertEquals(1, result.activeSpawners());
    }

    @Test
    void nearbySameTypeCapPreventsMoreSpawns() {
        World world = createWorld();
        MobSpawnerManager manager = world.mobSpawners();
        manager.register(0, 65, 0, 0);
        for (int i = 0; i < MobSpawnerManager.MAX_NEARBY_SAME_TYPE; i++) {
            world.livingEntities().spawn("minecraft:zombie", 20, 0.5 + i * 0.1, 65, 0.5);
        }

        var result = manager.tick(world, manager.snapshot().get(0).nextSpawnTick(),
                List.of(new MobSpawnerManager.PlayerPosition(0.5, 65, 0.5)), request -> true);

        assertEquals(0, result.spawned());
        assertEquals(1, result.capped());
    }

    @Test
    void invalidSpawnSpaceDoesNotCallSpawnHandler() {
        World world = createWorld();
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                world.setBlock(x, 66, z, BlockType.STONE);
                if (x == 0 && z == 0) continue;
                world.setBlock(x, 65, z, BlockType.STONE);
            }
        }
        MobSpawnerManager manager = world.mobSpawners();
        manager.register(0, 65, 0, 0);
        AtomicInteger calls = new AtomicInteger();

        var result = manager.tick(world, manager.snapshot().get(0).nextSpawnTick(),
                List.of(new MobSpawnerManager.PlayerPosition(0.5, 65, 0.5)),
                request -> { calls.incrementAndGet(); return true; });

        assertEquals(0, calls.get());
        assertEquals(0, result.spawned());
        assertEquals(MobSpawnerManager.MAX_SPAWN_ATTEMPTS, result.invalidPositions());
    }

    @Test
    void nearbyMobCapIncludesEntitiesAcrossChunkBoundaries() {
        World world = createWorld();
        world.getChunk(1, 0);
        world.setBlock(15, 65, 0, BlockType.SPAWNER);
        for (int i = 0; i < MobSpawnerManager.MAX_NEARBY_SAME_TYPE; i++) {
            world.livingEntities().spawn("minecraft:zombie", 20, 16.0 + i * 0.1, 65, 0.5);
        }
        MobSpawnerManager manager = new MobSpawnerManager();
        assertTrue(manager.register(15, 65, 0, 0));

        var result = manager.tick(world, 200,
                List.of(new MobSpawnerManager.PlayerPosition(15.5, 65, 0.5)), request -> true);

        assertEquals(1, result.capped());
        assertEquals(0, result.spawned());
    }

    @Test
    void flyingMobsCanSpawnWithoutSolidFloor() {
        World world = createWorld();
        world.setBlock(0, 65, 0, BlockType.SPAWNER);
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) world.setBlock(x, 64, z, BlockType.AIR);
        }
        MobSpawnerManager manager = new MobSpawnerManager();
        assertTrue(manager.register(0, 65, 0, 0));
        assertTrue(manager.configure(0, 65, 0, "minecraft:ghast", 20, 0));

        var result = manager.tick(world, 20,
                List.of(new MobSpawnerManager.PlayerPosition(0.5, 65, 0.5)), request -> true);

        assertTrue(result.spawned() > 0);
    }

    @Test
    void largeMobSpawnRequiresItsFullBodyClearance() {
        World world = createWorld();
        world.setBlock(0, 65, 0, BlockType.SPAWNER);
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) world.setBlock(x, 67, z, BlockType.STONE);
        }
        MobSpawnerManager manager = new MobSpawnerManager();
        assertTrue(manager.register(0, 65, 0, 0));
        assertTrue(manager.configure(0, 65, 0, "minecraft:warden", 20, 0));

        var result = manager.tick(world, 20,
                List.of(new MobSpawnerManager.PlayerPosition(0.5, 65, 0.5)), request -> true);

        assertEquals(0, result.spawned());
        assertTrue(result.invalidPositions() > 0);
    }

    @Test
    void spawnersInUnloadedChunksDoNotForceChunkLoads() {
        World world = new World("unloaded-spawner-test", 0L, new FlatWorldGenerator());
        MobSpawnerManager manager = world.mobSpawners();
        assertTrue(manager.register(32, 65, 32, System.currentTimeMillis() / 50L));
        assertEquals(0, world.loadedChunkCount());

        manager.tick(world, manager.snapshot().get(0).nextSpawnTick(),
                List.of(new MobSpawnerManager.PlayerPosition(32.5, 65, 32.5)), request -> true);

        assertEquals(0, world.loadedChunkCount());
    }

    @Test
    void spawnerWorkIsBoundedAndRoundRobinAcrossServerTicks() {
        World world = new World("spawner-work-budget", 0L, new FlatWorldGenerator());
        MobSpawnerManager manager = new MobSpawnerManager();
        for (int i = 0; i < MobSpawnerManager.MAX_SPAWNERS_PER_TICK + 1; i++) {
            assertTrue(manager.register(i * 16, 65, 0, 0));
        }

        var first = manager.tick(world, 1, List.of(), request -> true);
        var second = manager.tick(world, 2, List.of(), request -> true);
        var duplicate = manager.tick(world, 2, List.of(), request -> true);

        assertEquals(MobSpawnerManager.MAX_SPAWNERS_PER_TICK, first.processedSpawners());
        assertEquals(MobSpawnerManager.MAX_SPAWNERS_PER_TICK, second.processedSpawners());
        assertEquals(0, duplicate.processedSpawners());
        assertEquals(0, world.loadedChunkCount());
    }

    @Test
    void removingAndReregisteringSpawnerKeepsRoundRobinQueueUnique() {
        World world = new World("spawner-queue-reinsert-test", 0L, new FlatWorldGenerator());
        MobSpawnerManager manager = new MobSpawnerManager();
        int count = MobSpawnerManager.MAX_SPAWNERS_PER_TICK + 1;
        for (int i = 0; i < count; i++) {
            assertTrue(manager.register(i * 16, 65, 0, 0));
        }

        var first = manager.tick(world, 1, List.of(), request -> true);
        assertEquals(MobSpawnerManager.MAX_SPAWNERS_PER_TICK, first.processedSpawners());

        int lastX = (count - 1) * 16;
        assertTrue(manager.remove(lastX, 65, 0));
        assertTrue(manager.register(lastX, 65, 0, 2));

        var second = manager.tick(world, 2, List.of(), request -> true);
        var third = manager.tick(world, 3, List.of(), request -> true);
        assertEquals(MobSpawnerManager.MAX_SPAWNERS_PER_TICK, second.processedSpawners());
        assertEquals(MobSpawnerManager.MAX_SPAWNERS_PER_TICK, third.processedSpawners());
        assertEquals(count, third.trackedSpawners());
    }

    @Test
    void unloadedChunkPausesSpawnerCountdownByElapsedTicks() {
        World world = new World("unloaded-spawner-timer", 0L, new FlatWorldGenerator());
        MobSpawnerManager manager = new MobSpawnerManager();
        assertTrue(manager.register(32, 65, 32, 0));

        manager.tick(world, 0, List.of(new MobSpawnerManager.PlayerPosition(32.5, 65, 32.5)),
                request -> true);
        manager.tick(world, 10, List.of(new MobSpawnerManager.PlayerPosition(32.5, 65, 32.5)),
                request -> true);

        assertEquals(210, manager.snapshot().get(0).nextSpawnTick());
        assertEquals(0, world.loadedChunkCount());
    }

    @Test
    void nearbySpawnersShareTheSameTypeCapDuringOneTick() {
        World world = new World("shared-spawner-cap-test", 0L, new FlatWorldGenerator());
        world.setBlock(0, 65, 0, BlockType.SPAWNER);
        world.setBlock(1, 65, 0, BlockType.SPAWNER);
        MobSpawnerManager manager = world.mobSpawners();
        long due = manager.snapshot().stream().mapToLong(MobSpawnerState::nextSpawnTick).max().orElseThrow();
        AtomicInteger spawned = new AtomicInteger();

        manager.tick(world, due,
                List.of(new MobSpawnerManager.PlayerPosition(0.5, 65, 0.5)),
                request -> { spawned.incrementAndGet(); return true; });

        assertTrue(spawned.get() <= MobSpawnerManager.MAX_NEARBY_SAME_TYPE);
    }

    @Test
    void processesSpawnersWithBoundedRoundRobinBudgetAndOnlyOncePerTick() {
        World world = new World("spawner-budget-test", 0L, new FlatWorldGenerator());
        MobSpawnerManager manager = new MobSpawnerManager();
        for (int x = 0; x < MobSpawnerManager.MAX_SPAWNERS_PER_TICK + 2; x++) {
            world.setBlock(x, 65, 0, BlockType.SPAWNER);
            assertTrue(manager.register(x, 65, 0, 0));
        }
        var first = manager.tick(world, 200, List.of(), request -> true);
        var duplicate = manager.tick(world, 200, List.of(), request -> true);
        var second = manager.tick(world, 201, List.of(), request -> true);

        assertEquals(MobSpawnerManager.MAX_SPAWNERS_PER_TICK, first.processedSpawners());
        assertEquals(0, duplicate.processedSpawners());
        assertEquals(MobSpawnerManager.MAX_SPAWNERS_PER_TICK, second.processedSpawners());
        var states = manager.snapshot();
        assertEquals(401, states.get(0).nextSpawnTick());
        assertEquals(400, states.get(126).nextSpawnTick());
        assertEquals(400, states.get(127).nextSpawnTick());
        assertEquals(401, states.get(128).nextSpawnTick());
    }

    @Test
    void stopsFurtherAttemptsWhenSpawnerIsRemovedDuringSpawnCallback() {
        World world = createWorld();
        MobSpawnerManager manager = world.mobSpawners();
        AtomicInteger spawned = new AtomicInteger();
        long due = manager.snapshot().get(0).nextSpawnTick();

        var result = manager.tick(world, due,
                List.of(new MobSpawnerManager.PlayerPosition(0.5, 65, 0.5)),
                request -> {
                    spawned.incrementAndGet();
                    world.setBlock(0, 65, 0, BlockType.AIR);
                    return true;
                });

        assertEquals(1, spawned.get());
        assertEquals(1, result.spawned());
        assertTrue(manager.snapshot().isEmpty());
    }


    @Test
    void oneSpawnerBatchIsProcessedAtMostOncePerServerTick() {
        World world = createWorld();
        MobSpawnerManager manager = world.mobSpawners();
        long due = manager.snapshot().get(0).nextSpawnTick();
        AtomicInteger calls = new AtomicInteger();
        var first = manager.tick(world, due,
                List.of(new MobSpawnerManager.PlayerPosition(0.5, 65, 0.5)),
                request -> { calls.incrementAndGet(); return true; });
        var duplicate = manager.tick(world, due,
                List.of(new MobSpawnerManager.PlayerPosition(0.5, 65, 0.5)),
                request -> { calls.incrementAndGet(); return true; });

        assertEquals(1, first.processedSpawners());
        assertEquals(0, duplicate.processedSpawners());
        assertEquals(first.spawned(), calls.get());
    }

    @Test
    void spawnerWorkIsBoundedAndRotatesAcrossTicks() {
        World world = new World("spawner-budget-test", 0L, new FlatWorldGenerator());
        for (int i = 0; i <= MobSpawnerManager.MAX_SPAWNERS_PER_TICK; i++) {
            world.setBlock(i % 16, 65, i / 16, BlockType.SPAWNER);
        }
        MobSpawnerManager manager = world.mobSpawners();
        long due = manager.snapshot().stream().mapToLong(MobSpawnerState::nextSpawnTick)
                .max().orElseThrow();
        List<MobSpawnerManager.PlayerPosition> players = manager.snapshot().stream()
                .map(state -> new MobSpawnerManager.PlayerPosition(
                        state.x() + 0.5, state.y(), state.z() + 0.5))
                .toList();

        var first = manager.tick(world, due, players, request -> false);
        var second = manager.tick(world, due + 1, players, request -> false);

        assertEquals(MobSpawnerManager.MAX_SPAWNERS_PER_TICK, first.processedSpawners());
        assertEquals(MobSpawnerManager.MAX_SPAWNERS_PER_TICK, second.processedSpawners());
        assertEquals(MobSpawnerManager.MAX_SPAWNERS_PER_TICK + 1, first.trackedSpawners());
    }

    @Test
    void configurationAndRemovalAreValidated() {
        MobSpawnerManager manager = new MobSpawnerManager();
        assertTrue(manager.register(1, 65, 1, 10));
        assertTrue(manager.configure(1, 65, 1, "minecraft:skeleton", 100, 20));
        assertEquals("minecraft:skeleton", manager.snapshot().get(0).entityIdentifier());
        assertEquals(100, manager.snapshot().get(0).delayTicks());
        assertFalse(manager.configure(1, 65, 1, "minecraft:invalid id", 100, 20));
        assertFalse(manager.configure(1, 65, 1, "minecraft:zombie", 1, 20));
        assertTrue(manager.remove(1, 65, 1));
        assertTrue(manager.snapshot().isEmpty());
    }

    @Test
    void spawnerStateRejectsCoordinatesOutsideWorldBorder() {
        assertThrows(IllegalArgumentException.class, () ->
                new MobSpawnerState(30_000_001, 65, 0, "minecraft:zombie", 200, 300));
        assertThrows(IllegalArgumentException.class, () ->
                new MobSpawnerState(0, 65, -30_000_001, "minecraft:zombie", 200, 300));
    }

    @Test
    void blockChangeRegistersAndRemovesSpawner() {
        MobSpawnerManager manager = new MobSpawnerManager();
        manager.onBlockChanged(new World.BlockChange(2, 65, 2, BlockType.AIR, BlockType.SPAWNER), 50);
        assertEquals(1, manager.stats().trackedSpawners());
        manager.onBlockChanged(new World.BlockChange(2, 65, 2, BlockType.SPAWNER, BlockType.AIR), 51);
        assertEquals(0, manager.stats().trackedSpawners());
    }
    @Test
    void spawnerConfigurationAndTimerSurviveWorldRestart(@TempDir Path directory) throws IOException {
        WorldStorage storage = new WorldStorage(directory, "spawner-persistence");
        World first = new World("spawner-persistence", 1L, new FlatWorldGenerator(),
                0, 65, 0, storage, null, null, null, null);
        first.setBlock(3, 65, 3, BlockType.SPAWNER);
        long placedAt = Math.max(0L, System.nanoTime() / 50_000_000L);
        assertTrue(first.mobSpawners().configure(3, 65, 3,
                "minecraft:skeleton", 300, placedAt));
        first.saveAll();

        World restarted = new World("spawner-persistence", 1L, new FlatWorldGenerator(),
                0, 65, 0, new WorldStorage(directory, "spawner-persistence"),
                null, null, null, null);
        MobSpawnerState restored = restarted.mobSpawners().snapshot().get(0);
        long remainingAfterRestart = restored.nextSpawnTick()
                - Math.max(0L, System.nanoTime() / 50_000_000L);
        assertEquals("minecraft:skeleton", restored.entityIdentifier());
        assertEquals(300, restored.delayTicks());
        assertTrue(remainingAfterRestart >= 0 && remainingAfterRestart <= 300);
        assertEquals(BlockType.SPAWNER, restarted.getBlock(3, 65, 3));
    }

    @Test
    void corruptedSpawnerStorageIsRejected(@TempDir Path directory) throws IOException {
        MobSpawnerStorage storage = new MobSpawnerStorage(directory);
        storage.save(List.of(new MobSpawnerState(1, 65, 1, "minecraft:zombie", 200, 300)));
        Path file = directory.resolve("mob-spawners.dat");
        byte[] bytes = java.nio.file.Files.readAllBytes(file);
        bytes[5] ^= 0x7f;
        java.nio.file.Files.write(file, bytes);

        assertThrows(IOException.class, storage::load);
    }

    @Test
    void spawnValidationNeverLoadsNeighborChunks() {
        World world = new World("spawner-neighbor-chunk", 0L, new FlatWorldGenerator());
        world.getChunk(0, 0);
        MobSpawnerManager manager = world.mobSpawners();
        manager.register(15, 65, 0, 0);
        long due = manager.snapshot().get(0).nextSpawnTick();

        manager.tick(world, due,
                List.of(new MobSpawnerManager.PlayerPosition(15.5, 65, 0.5)), request -> true);

        assertFalse(world.isChunkLoadedAt(16, 0));
    }


    @Test
    void moreThan128ActiveSpawnersStayBoundedWithMultiplePlayersAtEntityCapacity() {
        World world = new World("spawner-capacity-load-test", 0L, new FlatWorldGenerator());
        MobSpawnerManager manager = new MobSpawnerManager();
        List<MobSpawnerManager.PlayerPosition> players = new java.util.ArrayList<>();
        int spawnerCount = MobSpawnerManager.MAX_SPAWNERS_PER_TICK + 1;

        for (int i = 0; i < spawnerCount; i++) {
            int x = i * 32 + 8;
            int z = 8;
            int chunkX = Math.floorDiv(x, 16);
            int chunkZ = Math.floorDiv(z, 16);
            for (int cx = chunkX - 1; cx <= chunkX + 1; cx++) {
                for (int cz = chunkZ - 1; cz <= chunkZ + 1; cz++) {
                    world.getChunk(cx, cz);
                }
            }
            world.setBlock(x, 65, z, BlockType.SPAWNER);
            assertTrue(manager.register(x, 65, z, 0));
            players.add(new MobSpawnerManager.PlayerPosition(x + 0.5, 65, z + 0.5));
        }

        for (int i = 0; i < 5_000; i++) {
            world.livingEntities().spawn("minecraft:cow", 20, 0.5, 65, 0.5);
        }
        assertEquals(5_000, world.livingEntities().size());

        long dueTick = manager.snapshot().stream()
                .mapToLong(MobSpawnerState::nextSpawnTick).max().orElseThrow();
        AtomicInteger rejectedAtCapacity = new AtomicInteger();
        var first = manager.tick(world, dueTick, players, request -> {
            rejectedAtCapacity.incrementAndGet();
            assertThrows(IllegalStateException.class, () ->
                    world.livingEntities().spawn(request.identifier(), 20,
                            request.x(), request.y(), request.z()));
            return false;
        });

        assertEquals(spawnerCount, first.trackedSpawners());
        assertEquals(MobSpawnerManager.MAX_SPAWNERS_PER_TICK, first.processedSpawners());
        assertEquals(MobSpawnerManager.MAX_SPAWNERS_PER_TICK, first.activeSpawners());
        assertEquals(MobSpawnerManager.MAX_SPAWNERS_PER_TICK * 2, first.attempts());
        assertEquals(MobSpawnerManager.MAX_SPAWNERS_PER_TICK, first.invalidPositions());
        assertEquals(MobSpawnerManager.MAX_SPAWNERS_PER_TICK, rejectedAtCapacity.get());

        var second = manager.tick(world, dueTick + 1, players, request -> {
            rejectedAtCapacity.incrementAndGet();
            assertThrows(IllegalStateException.class, () ->
                    world.livingEntities().spawn(request.identifier(), 20,
                            request.x(), request.y(), request.z()));
            return false;
        });

        assertEquals(MobSpawnerManager.MAX_SPAWNERS_PER_TICK, second.processedSpawners());
        assertEquals(2, second.attempts());
        assertEquals(1, second.invalidPositions());
        assertEquals(spawnerCount, rejectedAtCapacity.get());
        assertEquals(5_000, world.livingEntities().size());
    }

    @Test
    void spawnersCanUseTheLastLivingEntitySlotWithoutExceedingWorldCap() {
        World world = new World("spawner-last-slot-test", 0L, new FlatWorldGenerator());
        MobSpawnerManager manager = new MobSpawnerManager();
        List<MobSpawnerManager.PlayerPosition> players = new java.util.ArrayList<>();
        int spawnerCount = MobSpawnerManager.MAX_SPAWNERS_PER_TICK + 1;

        for (int i = 0; i < spawnerCount; i++) {
            int x = i * 32 + 8;
            int z = 8;
            int chunkX = Math.floorDiv(x, 16);
            int chunkZ = Math.floorDiv(z, 16);
            for (int cx = chunkX - 1; cx <= chunkX + 1; cx++) {
                for (int cz = chunkZ - 1; cz <= chunkZ + 1; cz++) {
                    world.getChunk(cx, cz);
                }
            }
            world.setBlock(x, 65, z, BlockType.SPAWNER);
            assertTrue(manager.register(x, 65, z, 0));
            players.add(new MobSpawnerManager.PlayerPosition(x + 0.5, 65, z + 0.5));
        }

        for (int i = 0; i < 4_999; i++) {
            world.livingEntities().spawn("minecraft:cow", 20, 0.5, 65, 0.5);
        }
        assertEquals(4_999, world.livingEntities().size());

        long dueTick = manager.snapshot().stream()
                .mapToLong(MobSpawnerState::nextSpawnTick).max().orElseThrow();
        java.util.concurrent.atomic.AtomicInteger spawned = new java.util.concurrent.atomic.AtomicInteger();
        var result = manager.tick(world, dueTick, players, request -> {
            try {
                world.livingEntities().spawn(request.identifier(), 20,
                        request.x(), request.y(), request.z());
                spawned.incrementAndGet();
                return true;
            } catch (IllegalStateException capacityReached) {
                return false;
            }
        });

        assertEquals(MobSpawnerManager.MAX_SPAWNERS_PER_TICK, result.processedSpawners());
        assertEquals(MobSpawnerManager.MAX_SPAWNERS_PER_TICK, result.activeSpawners());
        assertEquals(1, result.spawned());
        assertEquals(1, spawned.get());
        assertEquals(5_000, world.livingEntities().size());
    }

}
