package ru.nexora.world;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * The one-byte internal IDs are written directly into NEXORA chunk files.
 * Changing an existing value silently changes the meaning of every saved chunk,
 * so this mapping is an append-only persistence contract.
 */
class BlockTypePersistenceContractTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void preservesEveryPersistedInternalBlockId() throws Exception {
        String[] persistedOrder = {
                "AIR",
                "STONE",
                "DIRT",
                "GRASS_BLOCK",
                "BEDROCK",
                "COBBLESTONE",
                "GRAVEL",
                "GLASS",
                "OBSIDIAN",
                "NETHERRACK",
                "END_STONE",
                "COAL_BLOCK",
                "IRON_BLOCK",
                "GOLD_BLOCK",
                "DIAMOND_BLOCK",
                "EMERALD_BLOCK",
                "CHEST",
                "OAK_LOG",
                "OAK_PLANKS",
                "CRAFTING_TABLE",
                "FURNACE",
                "BLAST_FURNACE",
                "SMOKER",
                "SPAWNER",
                "OAK_LEAVES"
        };

        BlockType[] types = BlockType.values();
        assertEquals(persistedOrder.length, types.length,
                "New block types must be appended; existing persisted IDs must not be reordered or reused");

        WorldChunk chunk = new WorldChunk(-7, 11);
        for (int id = 0; id < persistedOrder.length; id++) {
            BlockType type = BlockType.valueOf(persistedOrder[id]);
            assertEquals(id, type.internalId(), type + " changed its persisted internal ID");
            assertEquals(type, BlockType.byInternalId(id));
            chunk.setBlock(id, 70, 0, type);
        }

        WorldStorage storage = new WorldStorage(temporaryDirectory, "BlockIdContract");
        storage.saveChunk(chunk);
        WorldChunk restored = storage.loadChunk(-7, 11).orElseThrow();

        for (int id = 0; id < persistedOrder.length; id++) {
            BlockType expected = BlockType.valueOf(persistedOrder[id]);
            assertNotNull(restored);
            assertEquals(expected, restored.getBlock(id, 70, 0),
                    "Chunk persistence changed the meaning of internal block ID " + id);
        }
    }
}
