package ru.nexora.inventory;

import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class SurvivalCraftingTest {
    private final CraftingRecipeRegistry recipes = CraftingRecipeRegistry.vanillaSubset();

    @Test
    void allToolTiersHaveExpectedIngredientsAndOutputs() {
        String[] tiers = {"wooden", "stone", "iron", "golden", "diamond"};
        String[] materials = {"oak_planks", "cobblestone", "iron_ingot", "gold_ingot", "diamond"};
        Map<String, Integer> counts = Map.of("pickaxe", 3, "axe", 3, "shovel", 1, "hoe", 2, "sword", 2);
        for (int i = 0; i < tiers.length; i++) {
            for (var entry : counts.entrySet()) {
                String id = "minecraft:" + tiers[i] + "_" + entry.getKey();
                CraftingRecipe recipe = recipes.find(id);
                assertNotNull(recipe, id);
                assertTrue(recipe.isShaped());
                assertEquals(entry.getValue().intValue(), recipe.ingredients().get("minecraft:" + materials[i]).intValue());
                assertEquals(entry.getKey().equals("sword") ? 1 : 2,
                        recipe.ingredients().get("minecraft:stick").intValue());
                assertEquals(id, recipe.result().itemId());
                assertEquals(1, recipe.result().maxStackSize());
                assertSame(recipe, recipes.findByUuid(recipe.uuid()));
            }
        }
    }

    @Test
    void woodenPickaxeConsumesOnlyMatchingGrid() {
        PlayerInventory player = new PlayerInventory();
        ContainerInventory grid = new ContainerInventory(9);
        for (int slot = 0; slot < 3; slot++) grid.setSlot(slot, new ItemStack("minecraft:oak_planks", 2, 64));
        grid.setSlot(4, new ItemStack("minecraft:stick", 2, 64));
        grid.setSlot(7, new ItemStack("minecraft:stick", 2, 64));
        CraftingService service = new CraftingService();
        var recipe = recipes.find("minecraft:wooden_pickaxe");
        assertEquals(CraftingService.Result.CRAFTED, service.craftFromGrid(player, grid, 0, 3, 3, recipe));
        assertEquals(1, player.count("minecraft:wooden_pickaxe"));
        assertEquals(1, grid.getSlot(4).orElseThrow().count());
        grid.setSlot(3, new ItemStack("minecraft:coal", 1, 64));
        var before = grid.snapshot();
        assertEquals(CraftingService.Result.INSUFFICIENT_INGREDIENTS,
                service.craftFromGrid(player, grid, 0, 3, 3, recipe));
        assertEquals(before, grid.snapshot());
    }

    @Test
    void commonBuildingAndUtilityRecipesHaveVanillaLayoutsAndOutputs() {
        CraftingRecipe boat = recipes.find("minecraft:oak_boat");
        assertEquals(java.util.List.of("P P", "PPP"), boat.pattern());
        assertEquals(5, boat.ingredients().get("minecraft:oak_planks"));
        assertEquals(1, boat.result().count());

        CraftingRecipe door = recipes.find("minecraft:oak_door");
        assertEquals(java.util.List.of("PP", "PP", "PP"), door.pattern());
        assertEquals("minecraft:wooden_door", door.result().itemId());
        assertEquals(3, door.result().count());

        CraftingRecipe trapdoor = recipes.find("minecraft:oak_trapdoor");
        assertEquals(java.util.List.of("PPP", "PPP"), trapdoor.pattern());
        assertEquals("minecraft:trapdoor", trapdoor.result().itemId());
        assertEquals(2, trapdoor.result().count());

        CraftingRecipe ladder = recipes.find("minecraft:ladder");
        assertEquals(7, ladder.ingredients().get("minecraft:stick"));
        assertEquals(3, ladder.result().count());

        CraftingRecipe bow = recipes.find("minecraft:bow");
        assertEquals(3, bow.ingredients().get("minecraft:stick"));
        assertEquals(3, bow.ingredients().get("minecraft:string"));
        assertEquals(1, bow.result().maxStackSize());
    }

    @Test
    void utilityRecipesHaveExpectedCounts() {
        assertEquals(Map.of("minecraft:cobblestone", 8), recipes.find("minecraft:furnace").ingredients());
        assertEquals(Map.of("minecraft:oak_planks", 8), recipes.find("minecraft:chest").ingredients());
        assertEquals(4, recipes.find("minecraft:torch").result().count());
    }
}
