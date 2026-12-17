package ru.nexora.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WorldLivingEntityManagerTest {
    @Test
    void occupiedChunkCollectionUsesSpatialIndexAndDeduplicatesActorsPerChunk() {
        WorldLivingEntityManager manager = new WorldLivingEntityManager();
        manager.spawn("minecraft:zombie", 20, 1, 64, 1);
        manager.spawn("minecraft:skeleton", 20, 14, 64, 14);
        manager.spawn("minecraft:creeper", 20, 32, 64, 0);

        java.util.Set<WorldChunkResidencyManager.ChunkCoordinate> chunks = new java.util.HashSet<>();
        manager.collectOccupiedChunkCoordinates(chunks);

        assertEquals(java.util.Set.of(
                new WorldChunkResidencyManager.ChunkCoordinate(0, 0),
                new WorldChunkResidencyManager.ChunkCoordinate(2, 0)), chunks);
    }

    @Test
    void spawnsTracksDamagesAndRemovesLivingActors() {
        WorldLivingEntityManager manager = new WorldLivingEntityManager();
        WorldLivingEntity zombie = manager.spawn(
                "minecraft:zombie", WorldLivingEntity.Family.UNDEAD, 20.0f, 4.5, 65, -2.5);

        assertTrue(zombie.uniqueId() < 0);
        assertTrue(zombie.runtimeId() > 0);
        assertEquals(1, manager.size());
        assertEquals(zombie, manager.find(zombie.runtimeId()).orElseThrow());

        var hit = manager.damage(zombie.runtimeId(), 5.0f).orElseThrow();
        assertEquals(5.0f, hit.appliedDamage(), 0.0001f);
        assertFalse(hit.killed());
        assertEquals(15.0f, manager.find(zombie.runtimeId()).orElseThrow().health(), 0.0001f);

        var fatal = manager.damage(zombie.runtimeId(), 100.0f).orElseThrow();
        assertTrue(fatal.killed());
        assertEquals(15.0f, fatal.appliedDamage(), 0.0001f);
        assertTrue(manager.find(zombie.runtimeId()).isEmpty());
        assertEquals(0, manager.size());
        assertTrue(manager.damage(zombie.runtimeId(), 1.0f).isEmpty());
    }

    @Test
    void residentChunkSnapshotUsesSpatialIndexAndTracksCrossChunkMovement() {
        WorldLivingEntityManager manager = new WorldLivingEntityManager();
        WorldLivingEntity nearby = manager.spawn("minecraft:zombie", 20, 15.5, 64, 0);
        WorldLivingEntity dormant = manager.spawn("minecraft:skeleton", 20, 80, 64, 80);

        var first = manager.snapshotInChunks(java.util.Set.of(
                new WorldChunkResidencyManager.ChunkCoordinate(0, 0)));
        assertEquals(2, first.totalEntities());
        assertEquals(java.util.List.of(nearby), first.residentEntities());

        manager.move(nearby.runtimeId(), 16.25, 64, 0).orElseThrow();
        var afterMove = manager.snapshotInChunks(java.util.Set.of(
                new WorldChunkResidencyManager.ChunkCoordinate(0, 0)));
        assertTrue(afterMove.residentEntities().isEmpty());

        var nextChunk = manager.snapshotInChunks(java.util.Set.of(
                new WorldChunkResidencyManager.ChunkCoordinate(1, 0)));
        assertEquals(1, nextChunk.residentEntities().size());
        assertEquals(nearby.runtimeId(), nextChunk.residentEntities().getFirst().runtimeId());
        assertEquals(16.25, nextChunk.residentEntities().getFirst().x(), 0.0001);

        manager.remove(nearby.runtimeId());
        var afterRemove = manager.snapshotInChunks(java.util.Set.of(
                new WorldChunkResidencyManager.ChunkCoordinate(1, 0)));
        assertEquals(1, afterRemove.totalEntities());
        assertTrue(afterRemove.residentEntities().isEmpty());
        assertEquals(dormant.runtimeId(), manager.snapshot().getFirst().runtimeId());
    }

    @Test
    void residentSnapshotsStayOrderedAcrossChunksWithoutDuplicateActors() {
        WorldLivingEntityManager manager = new WorldLivingEntityManager();
        WorldLivingEntity first = manager.spawn("minecraft:zombie", 20, 32, 64, 0);
        WorldLivingEntity second = manager.spawn("minecraft:skeleton", 20, 0, 64, 0);
        WorldLivingEntity third = manager.spawn("minecraft:spider", 20, -16, 64, 0);

        var snapshot = manager.snapshotInChunks(new java.util.HashSet<>(java.util.List.of(
                new WorldChunkResidencyManager.ChunkCoordinate(-1, 0),
                new WorldChunkResidencyManager.ChunkCoordinate(2, 0),
                new WorldChunkResidencyManager.ChunkCoordinate(0, 0),
                new WorldChunkResidencyManager.ChunkCoordinate(2, 0))));

        assertEquals(java.util.List.of(first, second, third), snapshot.residentEntities());
        assertEquals(3, snapshot.residentEntities().stream()
                .map(WorldLivingEntity::runtimeId).distinct().count());
    }

    @Test
    void packedChunkKeySnapshotMatchesCoordinateSnapshotWithoutTemporaryCoordinates() {
        WorldLivingEntityManager manager = new WorldLivingEntityManager();
        WorldLivingEntity first = manager.spawn("minecraft:zombie", 20, 32, 64, 0);
        WorldLivingEntity second = manager.spawn("minecraft:skeleton", 20, 0, 64, 0);
        manager.spawn("minecraft:spider", 20, 160, 64, 160);

        java.util.Set<Long> keys = java.util.Set.of(
                (2L << 32), 0L, (2L << 32) | 2L);
        var packed = manager.snapshotInChunkKeys(keys);
        var coordinates = manager.snapshotInChunks(java.util.Set.of(
                new WorldChunkResidencyManager.ChunkCoordinate(2, 0),
                new WorldChunkResidencyManager.ChunkCoordinate(0, 0),
                new WorldChunkResidencyManager.ChunkCoordinate(2, 2)));

        assertEquals(java.util.List.of(first, second), packed.residentEntities());
        assertEquals(coordinates, packed);
    }

    @Test
    void infersUndeadAndArthropodFamiliesForCombatEnchantments() {
        assertEquals(WorldLivingEntity.Family.UNDEAD,
                WorldLivingEntity.familyForIdentifier("minecraft:zombie"));
        assertEquals(WorldLivingEntity.Family.UNDEAD,
                WorldLivingEntity.familyForIdentifier("minecraft:wither_skeleton"));
        assertEquals(WorldLivingEntity.Family.UNDEAD,
                WorldLivingEntity.familyForIdentifier("minecraft:bogged"));
        assertEquals(WorldLivingEntity.Family.ARTHROPOD,
                WorldLivingEntity.familyForIdentifier("minecraft:cave_spider"));
        assertEquals(WorldLivingEntity.Family.ARTHROPOD,
                WorldLivingEntity.familyForIdentifier("minecraft:bee"));
        assertEquals(WorldLivingEntity.Family.NORMAL,
                WorldLivingEntity.familyForIdentifier("minecraft:creeper"));
    }

    @Test
    void fireTicksDamageLivingActorAndClearAtExpiry() {
        WorldLivingEntityManager manager = new WorldLivingEntityManager();
        WorldLivingEntity spider = manager.spawn(
                "minecraft:spider", WorldLivingEntity.Family.ARTHROPOD, 16.0f, 0, 65, 0);
        manager.ignite(spider.runtimeId(), 4, 0).orElseThrow();

        assertEquals(1, manager.tickFire(1_000).size());
        assertEquals(15.0f, manager.find(spider.runtimeId()).orElseThrow().health(), 0.0001f);
        assertEquals(1, manager.tickFire(2_000).size());
        assertEquals(14.0f, manager.find(spider.runtimeId()).orElseThrow().health(), 0.0001f);
        assertEquals(1, manager.tickFire(3_000).size());
        assertEquals(13.0f, manager.find(spider.runtimeId()).orElseThrow().health(), 0.0001f);
        assertTrue(manager.tickFire(4_000).isEmpty());
        assertEquals(0, manager.find(spider.runtimeId()).orElseThrow().fireUntilMillis());
    }

    @Test
    void fireProcessingUsesOnlyBurningActorsAndCleansTheSecondaryIndex() {
        WorldLivingEntityManager manager = new WorldLivingEntityManager();
        for (int i = 0; i < 1_000; i++) {
            manager.spawn("minecraft:zombie", 20, i * 2.0, 64, 0);
        }
        WorldLivingEntity burning = manager.spawn("minecraft:spider", 2, 2_100, 64, 0);
        assertEquals(0, manager.burningEntityCount());

        manager.ignite(burning.runtimeId(), 2, 0).orElseThrow();
        assertEquals(1, manager.burningEntityCount());
        assertEquals(1, manager.tickFire(1_000).size());
        assertEquals(1, manager.burningEntityCount());
        assertTrue(manager.tickFire(2_000).isEmpty());
        assertEquals(0, manager.burningEntityCount());

        manager.ignite(burning.runtimeId(), 5, 3_000).orElseThrow();
        assertEquals(1, manager.burningEntityCount());
        manager.damage(burning.runtimeId(), 100).orElseThrow();
        assertEquals(0, manager.burningEntityCount());
    }

    @Test
    void movesLivingActorWithoutChangingHealthOrCombatState() {
        WorldLivingEntityManager manager = new WorldLivingEntityManager();
        WorldLivingEntity zombie = manager.spawn("minecraft:zombie", 20, 1, 65, 2);
        manager.ignite(zombie.runtimeId(), 5, 100).orElseThrow();

        WorldLivingEntity moved = manager.move(zombie.runtimeId(), 1.25, 65, 2.5).orElseThrow();
        assertEquals(1.25, moved.x(), 0.0001);
        assertEquals(65.0, moved.y(), 0.0001);
        assertEquals(2.5, moved.z(), 0.0001);
        assertEquals(20.0f, moved.health(), 0.0001f);
        assertEquals(5_100L, moved.fireUntilMillis());
        assertTrue(manager.move(999_999, 0, 65, 0).isEmpty());
        assertThrows(IllegalArgumentException.class,
                () -> manager.move(zombie.runtimeId(), Double.NaN, 65, 0));
    }

    @Test
    void updatesPhysicsPositionAndVelocityInOneStateReplacement() {
        WorldLivingEntityManager manager = new WorldLivingEntityManager();
        WorldLivingEntity zombie = manager.spawn("minecraft:zombie", 20, 1, 65, 2);
        manager.ignite(zombie.runtimeId(), 5, 100).orElseThrow();

        WorldLivingEntity updated = manager.updatePhysicsState(
                zombie.runtimeId(), 1.25, 64.9, 2.5, 0.2, -0.08, 0.1).orElseThrow();

        assertEquals(1.25, updated.x(), 0.0001);
        assertEquals(64.9, updated.y(), 0.0001);
        assertEquals(2.5, updated.z(), 0.0001);
        assertEquals(0.2, updated.velocityX(), 0.0001);
        assertEquals(-0.08, updated.velocityY(), 0.0001);
        assertEquals(0.1, updated.velocityZ(), 0.0001);
        assertEquals(20.0f, updated.health(), 0.0001f);
        assertEquals(5_100L, updated.fireUntilMillis());
        assertTrue(manager.updatePhysicsState(999_999, 0, 65, 0, 0, 0, 0).isEmpty());
        assertThrows(IllegalArgumentException.class,
                () -> manager.updatePhysicsState(zombie.runtimeId(),
                        Double.NaN, 65, 0, 0, 0, 0));
        assertThrows(IllegalArgumentException.class,
                () -> manager.updatePhysicsState(zombie.runtimeId(),
                        0, 65, 0, 101, 0, 0));
    }

    @Test
    void validatesSpawnAndDamageInputs() {
        WorldLivingEntityManager manager = new WorldLivingEntityManager();
        assertThrows(IllegalArgumentException.class, () -> manager.spawn(
                "zombie", WorldLivingEntity.Family.UNDEAD, 20, 0, 65, 0));
        assertThrows(IllegalArgumentException.class, () -> manager.spawn(
                "minecraft:zombie", WorldLivingEntity.Family.UNDEAD, Float.NaN, 0, 65, 0));
        assertThrows(IllegalArgumentException.class, () -> manager.damage(1, Float.NaN));
        assertThrows(IllegalArgumentException.class, () -> manager.setVelocity(1, 101, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> manager.tickFire(-1));
    }
    @Test
    void snapshotsRemainOrderedByRuntimeIdWithoutPostSorting() {
        WorldLivingEntityManager manager = new WorldLivingEntityManager();
        WorldLivingEntity first = manager.spawn("minecraft:zombie", 20, 0, 64, 0);
        WorldLivingEntity second = manager.spawn("minecraft:skeleton", 20, 1, 64, 0);
        WorldLivingEntity third = manager.spawn("minecraft:spider", 20, 2, 64, 0);

        assertEquals(java.util.List.of(first, second, third), manager.snapshot());
        assertTrue(manager.snapshot().get(0).runtimeId()
                < manager.snapshot().get(1).runtimeId());
        assertTrue(manager.snapshot().get(1).runtimeId()
                < manager.snapshot().get(2).runtimeId());
    }

    @Test
    void entityCountTracksFireDeathsAndExplicitRemoval() {
        WorldLivingEntityManager manager = new WorldLivingEntityManager();
        WorldLivingEntity spider = manager.spawn("minecraft:spider", 1, 0, 64, 0);
        WorldLivingEntity zombie = manager.spawn("minecraft:zombie", 20, 1, 64, 0);
        assertEquals(2, manager.size());

        manager.ignite(spider.runtimeId(), 4, 0).orElseThrow();
        var fireDamage = manager.tickFire(1_000);
        assertEquals(1, fireDamage.size());
        assertTrue(fireDamage.getFirst().killed());
        assertEquals(1, manager.size());

        assertTrue(manager.remove(zombie.runtimeId()));
        assertEquals(0, manager.size());
        assertFalse(manager.remove(zombie.runtimeId()));
        assertEquals(0, manager.size());
    }

}
