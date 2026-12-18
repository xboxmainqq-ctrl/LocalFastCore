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
    void woodFamiliesHavePlanksToolsStorageAndVariantBuildingRecipes() {
        String[] families = {
                "spruce", "birch", "jungle", "acacia", "dark_oak",
                "mangrove", "cherry", "pale_oak", "bamboo", "crimson", "warped"
        };
        for (String wood : families) {
            String planks = "minecraft:" + wood + "_planks";
            String plankRecipeId = "minecraft:" + wood + "_planks_from_log";
            CraftingRecipe plankRecipe = recipes.find(plankRecipeId);
            assertNotNull(plankRecipe, plankRecipeId);
            assertEquals(wood.equals("bamboo") ? 2 : 4, plankRecipe.result().count());
            assertEquals("minecraft:" + (wood.equals("crimson") || wood.equals("warped")
                    ? wood + "_stem" : wood.equals("bamboo") ? "bamboo_block" : wood + "_log"),
                    plankRecipe.ingredients().keySet().iterator().next());

            for (String tool : new String[] {"pickaxe", "axe", "shovel", "hoe", "sword"}) {
                CraftingRecipe alternative = recipes.find("minecraft:wooden_" + tool + "_from_" + wood);
                assertNotNull(alternative, wood + " " + tool);
                assertEquals("minecraft:wooden_" + tool, alternative.result().itemId());
            }
            assertNotNull(recipes.find("minecraft:sticks_from_" + wood + "_planks"));
            assertNotNull(recipes.find("minecraft:crafting_table_from_" + wood + "_planks"));
            assertNotNull(recipes.find("minecraft:chest_from_" + wood + "_planks"));
            assertNotNull(recipes.find("minecraft:" + wood + "_door"));
            assertNotNull(recipes.find("minecraft:" + wood + "_trapdoor"));
        }

        for (String wood : new String[] {
                "spruce", "birch", "jungle", "acacia", "dark_oak",
                "mangrove", "cherry", "pale_oak"
        }) {
            CraftingRecipe boat = recipes.find("minecraft:" + wood + "_boat");
            assertNotNull(boat, wood + " boat");
            assertEquals("minecraft:" + wood + "_boat", boat.result().itemId());
        }
        assertEquals("minecraft:bamboo_raft", recipes.find("minecraft:bamboo_raft").result().itemId());
    }

    @Test
    void woodFamiliesHaveBuildingDecorationAndRedstoneRecipes() {
        String[] families = {
                "oak", "spruce", "birch", "jungle", "acacia", "dark_oak",
                "mangrove", "cherry", "pale_oak", "bamboo", "crimson", "warped"
        };
        for (String wood : families) {
            String prefix = "minecraft:" + wood + "_";
            CraftingRecipe stairs = recipes.find(prefix + "stairs");
            assertNotNull(stairs, wood + " stairs");
            assertEquals(6, stairs.result().count());
            assertEquals(6, stairs.ingredients().get(prefix + "planks"));

            CraftingRecipe slab = recipes.find(prefix + "slab");
            assertNotNull(slab, wood + " slab");
            assertEquals(6, slab.result().count());

            CraftingRecipe fence = recipes.find(prefix + "fence");
            assertNotNull(fence, wood + " fence");
            assertEquals(3, fence.result().count());
            assertEquals(Map.of(prefix + "planks", 4, "minecraft:stick", 2), fence.ingredients());

            CraftingRecipe gate = recipes.find(prefix + "fence_gate");
            assertNotNull(gate, wood + " fence gate");
            assertEquals(1, gate.result().count());

            CraftingRecipe button = recipes.find(prefix + "button");
            assertNotNull(button, wood + " button");
            assertEquals(1, button.result().count());

            CraftingRecipe plate = recipes.find(prefix + "pressure_plate");
            assertNotNull(plate, wood + " pressure plate");
            assertEquals(1, plate.result().count());

            CraftingRecipe sign = recipes.find(prefix + "sign");
            assertNotNull(sign, wood + " sign");
            assertEquals(3, sign.result().count());
            assertEquals(1, sign.ingredients().get("minecraft:stick"));
        }
        assertEquals("minecraft:fence_gate", recipes.find("minecraft:oak_fence_gate").result().itemId());
        assertEquals("minecraft:wooden_button", recipes.find("minecraft:oak_button").result().itemId());
        assertEquals("minecraft:wooden_pressure_plate",
                recipes.find("minecraft:oak_pressure_plate").result().itemId());
    }

    @Test
    void everyWoodFamilyCanCraftUtilityWorkstationsAndStorage() {
        String[] families = {
                "oak", "spruce", "birch", "jungle", "acacia", "dark_oak",
                "mangrove", "cherry", "pale_oak", "bamboo", "crimson", "warped"
        };
        for (String wood : families) {
            String suffix = "_from_" + wood + "_planks";
            CraftingRecipe barrel = recipes.find("minecraft:barrel" + suffix);
            assertNotNull(barrel);
            assertEquals(Map.of("minecraft:" + wood + "_planks", 6,
                    "minecraft:" + wood + "_slab", 2), barrel.ingredients());
            assertEquals(7, recipes.find("minecraft:composter" + suffix)
                    .ingredients().get("minecraft:" + wood + "_slab"));
            CraftingRecipe cartography = recipes.find("minecraft:cartography_table" + suffix);
            assertEquals(java.util.List.of("HH", "PP", "PP"), cartography.pattern());
            assertEquals(Map.of("minecraft:" + wood + "_planks", 4, "minecraft:paper", 2),
                    cartography.ingredients());
            CraftingRecipe fletching = recipes.find("minecraft:fletching_table" + suffix);
            assertEquals(java.util.List.of("FF", "PP", "PP"), fletching.pattern());
            assertEquals(Map.of("minecraft:" + wood + "_planks", 4, "minecraft:flint", 2),
                    fletching.ingredients());
            assertEquals(java.util.List.of("SS", "PP"), recipes.find("minecraft:loom" + suffix).pattern());
            assertEquals("minecraft:jukebox", recipes.find("minecraft:jukebox" + suffix).result().itemId());
        }
    }

    @Test
    void progressionWorkstationsAndUtilityBlocksHaveVanillaIngredients() {
        assertEquals(Map.of("minecraft:oak_planks", 6, "minecraft:book", 3),
                recipes.find("minecraft:bookshelf").ingredients());
        assertEquals(Map.of("minecraft:oak_slab", 4, "minecraft:bookshelf", 1),
                recipes.find("minecraft:lectern").ingredients());
        assertEquals(Map.of("minecraft:stick", 2, "minecraft:stone_block_slab", 1,
                        "minecraft:oak_planks", 2),
                recipes.find("minecraft:grindstone").ingredients());
        assertEquals(Map.of("minecraft:iron_ingot", 2, "minecraft:oak_planks", 4),
                recipes.find("minecraft:smithing_table").ingredients());
        assertEquals(Map.of("minecraft:stick", 3, "minecraft:coal", 1, "minecraft:oak_log", 3),
                recipes.find("minecraft:campfire").ingredients());
        assertEquals(Map.of("minecraft:iron_nugget", 8, "minecraft:torch", 1),
                recipes.find("minecraft:lantern").ingredients());
        assertEquals(Map.of("minecraft:iron_ingot", 1, "minecraft:stone", 3),
                recipes.find("minecraft:stonecutter").ingredients());
        assertEquals(Map.of("minecraft:iron_block", 3, "minecraft:iron_ingot", 2),
                recipes.find("minecraft:anvil").ingredients());
        assertEquals(Map.of("minecraft:blaze_rod", 1, "minecraft:cobblestone", 3),
                recipes.find("minecraft:brewing_stand").ingredients());
        assertEquals(Map.of("minecraft:book", 1, "minecraft:diamond", 2, "minecraft:obsidian", 4),
                recipes.find("minecraft:enchanting_table").ingredients());
    }

    @Test
    void explorationTransportAndRedstoneRecipesUseVanillaIngredients() {
        assertEquals(Map.of("minecraft:sugar_cane", 3), recipes.find("minecraft:paper").ingredients());
        assertEquals(3, recipes.find("minecraft:paper").result().count());
        assertEquals(Map.of("minecraft:paper", 3, "minecraft:leather", 1),
                recipes.find("minecraft:book").ingredients());
        assertEquals(Map.of("minecraft:iron_ingot", 4, "minecraft:redstone", 1),
                recipes.find("minecraft:compass").ingredients());
        assertEquals(Map.of("minecraft:paper", 8, "minecraft:compass", 1),
                recipes.find("minecraft:empty_map").ingredients());
        assertEquals(16, recipes.find("minecraft:rail").result().count());
        assertEquals(6, recipes.find("minecraft:golden_rail").result().count());
        assertEquals(Map.of("minecraft:iron_ingot", 5, "minecraft:chest", 1),
                recipes.find("minecraft:hopper").ingredients());
        assertEquals(Map.of("minecraft:oak_planks", 3, "minecraft:cobblestone", 4,
                        "minecraft:iron_ingot", 1, "minecraft:redstone", 1),
                recipes.find("minecraft:piston").ingredients());
        assertEquals(Map.of("minecraft:redstone_torch", 2, "minecraft:redstone", 1,
                        "minecraft:stone", 3), recipes.find("minecraft:repeater").ingredients());
        assertEquals(Map.of("minecraft:redstone_torch", 3, "minecraft:quartz", 1,
                        "minecraft:stone", 3), recipes.find("minecraft:comparator").ingredients());
        assertEquals(Map.of("minecraft:gunpowder", 5, "minecraft:sand", 4),
                recipes.find("minecraft:tnt").ingredients());
        assertEquals(Map.of("minecraft:cobblestone", 7, "minecraft:bow", 1,
                        "minecraft:redstone", 1), recipes.find("minecraft:dispenser").ingredients());
        assertEquals(Map.of("minecraft:chest", 1, "minecraft:tripwire_hook", 1),
                recipes.find("minecraft:trapped_chest").ingredients());
        assertEquals(Map.of("minecraft:string", 5, "minecraft:slime_ball", 1),
                recipes.find("minecraft:lead").ingredients());
        assertEquals(Map.of("minecraft:stick", 6, "minecraft:stone_block_slab", 1),
                recipes.find("minecraft:armor_stand").ingredients());
        assertEquals(Map.of("minecraft:iron_ingot", 5),
                recipes.find("minecraft:minecart").ingredients());
        assertEquals(Map.of("minecraft:minecart", 1, "minecraft:chest", 1),
                recipes.find("minecraft:chest_minecart").ingredients());
        assertEquals(Map.of("minecraft:minecart", 1, "minecraft:tnt", 1),
                recipes.find("minecraft:tnt_minecart").ingredients());
        assertEquals(Map.of("minecraft:minecart", 1, "minecraft:hopper", 1),
                recipes.find("minecraft:hopper_minecart").ingredients());
        assertEquals(Map.of("minecraft:oak_planks", 6, "minecraft:iron_ingot", 1),
                recipes.find("minecraft:shield").ingredients());
        assertEquals(Map.of("minecraft:string", 1, "minecraft:stick", 3,
                        "minecraft:tripwire_hook", 1, "minecraft:iron_ingot", 1),
                recipes.find("minecraft:crossbow").ingredients());
        assertEquals(4, recipes.find("minecraft:arrow").result().count());
        assertEquals(3, recipes.find("minecraft:firework_rocket").result().count());
        assertEquals(Map.of("minecraft:bamboo", 6, "minecraft:string", 1),
                recipes.find("minecraft:scaffolding").ingredients());
        assertEquals(Map.of("minecraft:obsidian", 8, "minecraft:ender_eye", 1),
                recipes.find("minecraft:ender_chest").ingredients());
        assertEquals(Map.of("minecraft:glass", 7, "minecraft:ender_eye", 1,
                        "minecraft:ghast_tear", 1), recipes.find("minecraft:end_crystal").ingredients());
        assertEquals(Map.of("minecraft:glass", 5, "minecraft:nether_star", 1,
                        "minecraft:obsidian", 3), recipes.find("minecraft:beacon").ingredients());
    }

    @Test
    void alternateWoodToolRecipeUsesWoodenToolOutputNotRecipeIdentifier() {
        CraftingRecipe recipe = recipes.find("minecraft:wooden_pickaxe_from_spruce");
        assertNotNull(recipe);
        assertEquals("minecraft:wooden_pickaxe", recipe.result().itemId());
        assertEquals(Map.of("minecraft:spruce_planks", 3, "minecraft:stick", 2), recipe.ingredients());
    }

    @Test
    void utilityRecipesHaveExpectedCounts() {
        assertEquals(Map.of("minecraft:cobblestone", 8), recipes.find("minecraft:furnace").ingredients());
        assertEquals(Map.of("minecraft:oak_planks", 8), recipes.find("minecraft:chest").ingredients());
        assertEquals(4, recipes.find("minecraft:torch").result().count());
    }

    @Test
    void resourceCompressionAlchemyCopperAndEndgameRecipesAreRegistered() {
        assertEquals(Map.of("minecraft:string", 4),
                recipes.find("minecraft:white_wool_from_string").ingredients());
        assertEquals(3, recipes.find("minecraft:white_carpet_from_wool").result().count());
        assertEquals(Map.of("minecraft:honeycomb", 4),
                recipes.find("minecraft:honeycomb_block").ingredients());
        assertEquals(Map.of("minecraft:blaze_rod", 1),
                recipes.find("minecraft:blaze_powder").ingredients());
        assertEquals(Map.of("minecraft:blaze_powder", 1, "minecraft:slime_ball", 1),
                recipes.find("minecraft:magma_cream").ingredients());
        assertEquals(Map.of("minecraft:spider_eye", 1, "minecraft:brown_mushroom", 1,
                        "minecraft:sugar", 1),
                recipes.find("minecraft:fermented_spider_eye").ingredients());
        assertEquals(Map.of("minecraft:blaze_powder", 1, "minecraft:ender_pearl", 1),
                recipes.find("minecraft:ender_eye").ingredients());
        assertEquals(Map.of("minecraft:glowstone_dust", 4),
                recipes.find("minecraft:glowstone").ingredients());
        assertEquals(Map.of("minecraft:gunpowder", 1, "minecraft:coal", 1,
                        "minecraft:blaze_powder", 1),
                recipes.find("minecraft:fire_charge").ingredients());

        assertEquals(Map.of("minecraft:redstone", 9),
                recipes.find("minecraft:redstone_block").ingredients());
        assertEquals(Map.of("minecraft:iron_ingot", 9),
                recipes.find("minecraft:iron_block").ingredients());
        assertEquals(Map.of("minecraft:copper_ingot", 9),
                recipes.find("minecraft:copper_block").ingredients());
        assertEquals(Map.of("minecraft:raw_iron", 9),
                recipes.find("minecraft:raw_iron_block").ingredients());
        assertEquals(Map.of("minecraft:bone_meal", 9),
                recipes.find("minecraft:bone_block").ingredients());
        assertEquals(Map.of("minecraft:wheat", 9),
                recipes.find("minecraft:hay_block").ingredients());
        assertEquals(Map.of("minecraft:dried_kelp", 9),
                recipes.find("minecraft:dried_kelp_block").ingredients());

        assertEquals(3, recipes.find("minecraft:iron_door").result().count());
        assertEquals(Map.of("minecraft:iron_ingot", 4),
                recipes.find("minecraft:iron_trapdoor").ingredients());
        assertEquals(2, recipes.find("minecraft:tripwire_hook").result().count());
        assertEquals(Map.of("minecraft:copper_ingot", 3),
                recipes.find("minecraft:lightning_rod").ingredients());
        assertEquals(Map.of("minecraft:iron_ingot", 2),
                recipes.find("minecraft:heavy_weighted_pressure_plate").ingredients());
        assertEquals(Map.of("minecraft:gold_ingot", 2),
                recipes.find("minecraft:light_weighted_pressure_plate").ingredients());
        assertEquals(Map.of("minecraft:iron_ingot", 5, "minecraft:redstone", 2,
                        "minecraft:crafting_table", 1, "minecraft:dropper", 1),
                recipes.find("minecraft:crafter").ingredients());

        assertEquals(Map.of("minecraft:quartz", 4),
                recipes.find("minecraft:quartz_block").ingredients());
        assertEquals(Map.of("minecraft:prismarine_shard", 9),
                recipes.find("minecraft:prismarine_bricks").ingredients());
        assertEquals(Map.of("minecraft:prismarine_shard", 4,
                        "minecraft:prismarine_crystals", 5),
                recipes.find("minecraft:sea_lantern").ingredients());
        assertEquals(Map.of("minecraft:amethyst_shard", 4, "minecraft:glass", 1),
                recipes.find("minecraft:tinted_glass").ingredients());
        assertEquals(Map.of("minecraft:glowstone", 3, "minecraft:crying_obsidian", 6),
                recipes.find("minecraft:respawn_anchor").ingredients());
        assertEquals(Map.of("minecraft:nautilus_shell", 8, "minecraft:heart_of_the_sea", 1),
                recipes.find("minecraft:conduit").ingredients());
        assertEquals(Map.of("minecraft:chiseled_stone_bricks", 8, "minecraft:netherite_ingot", 1),
                recipes.find("minecraft:lodestone").ingredients());

        for (String wood : new String[] {"oak", "spruce", "birch", "jungle", "acacia",
                "dark_oak", "mangrove", "cherry", "pale_oak"}) {
            CraftingRecipe chestBoat = recipes.find("minecraft:" + wood + "_chest_boat");
            assertNotNull(chestBoat, wood + " chest boat");
            assertEquals(Map.of("minecraft:" + wood + "_boat", 1, "minecraft:chest", 1),
                    chestBoat.ingredients());
            assertEquals("minecraft:" + wood + "_chest_boat", chestBoat.result().itemId());
        }
    }


    @Test
    void advancedUtilityFireworkAndTurtleRecipesUseVerifiedItems() {
        assertEquals(Map.of("minecraft:book", 1, "minecraft:feather", 1, "minecraft:ink_sac", 1),
                recipes.find("minecraft:writable_book").ingredients());
        CraftingRecipe endRod = recipes.find("minecraft:end_rod");
        assertEquals(Map.of("minecraft:blaze_rod", 1, "minecraft:popped_chorus_fruit", 1),
                endRod.ingredients());
        assertEquals(4, endRod.result().count());
        assertEquals(Map.of("minecraft:turtle_scute", 5),
                recipes.find("minecraft:turtle_helmet").ingredients());
        assertEquals(Map.of("minecraft:gunpowder", 1, "minecraft:white_dye", 1),
                recipes.find("minecraft:firework_star_from_white_dye").ingredients());
        assertEquals("minecraft:firework_star",
                recipes.find("minecraft:firework_star_from_magenta_dye").result().itemId());
        for (String color : new String[] {"white", "orange", "magenta", "light_blue", "yellow", "lime",
                "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"}) {
            assertNotNull(recipes.find("minecraft:firework_star_from_" + color + "_dye"), color);
        }
    }

    @Test
    void naturalDyeSourcesAndColorMixingRecipesAreRegistered() {
        assertEquals(Map.of("minecraft:bone", 1),
                recipes.find("minecraft:bone_meal_from_bone").ingredients());
        assertEquals(3, recipes.find("minecraft:bone_meal_from_bone").result().count());
        assertEquals(Map.of("minecraft:bone_meal", 1),
                recipes.find("minecraft:white_dye_from_bone_meal").ingredients());
        assertEquals(Map.of("minecraft:ink_sac", 1),
                recipes.find("minecraft:black_dye_from_ink_sac").ingredients());
        assertEquals(Map.of("minecraft:cocoa_beans", 1),
                recipes.find("minecraft:brown_dye_from_cocoa_beans").ingredients());
        assertEquals(Map.of("minecraft:lapis_lazuli", 1),
                recipes.find("minecraft:blue_dye_from_lapis").ingredients());
        assertEquals(Map.of("minecraft:blue_dye", 1, "minecraft:white_dye", 1),
                recipes.find("minecraft:light_blue_dye_from_mixing").ingredients());
        assertEquals(Map.of("minecraft:red_dye", 1, "minecraft:yellow_dye", 1),
                recipes.find("minecraft:orange_dye_from_mixing").ingredients());
        assertEquals(Map.of("minecraft:green_dye", 1, "minecraft:white_dye", 1),
                recipes.find("minecraft:lime_dye_from_mixing").ingredients());
        assertEquals(2, recipes.find("minecraft:purple_dye_from_mixing").result().count());
        assertEquals(2, recipes.find("minecraft:cyan_dye_from_mixing").result().count());
        assertEquals(2, recipes.find("minecraft:pink_dye_from_mixing").result().count());
        assertEquals(2, recipes.find("minecraft:gray_dye_from_mixing").result().count());

        CraftingRecipe sunflower = recipes.find("minecraft:sunflower_to_yellow_dye");
        assertEquals("minecraft:yellow_dye", sunflower.result().itemId());
        assertEquals(2, sunflower.result().count());
        assertEquals(Map.of("minecraft:cornflower", 1),
                recipes.find("minecraft:cornflower_to_blue_dye").ingredients());
        assertEquals(2, recipes.find("minecraft:rose_bush_to_red_dye").result().count());
    }

    @Test
    void coloredConcreteCandlesAndShulkerBoxesHaveVerifiedRecipes() {
        assertEquals(Map.of("minecraft:string", 1, "minecraft:honeycomb", 1),
                recipes.find("minecraft:candle").ingredients());
        assertEquals(Map.of("minecraft:chest", 1, "minecraft:shulker_shell", 2),
                recipes.find("minecraft:shulker_box").ingredients());
        assertEquals("minecraft:undyed_shulker_box", recipes.find("minecraft:shulker_box").result().itemId());

        String[] colors = {"white", "orange", "magenta", "light_blue", "yellow", "lime",
                "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown",
                "green", "red", "black"};
        for (String color : colors) {
            String dye = "minecraft:" + color + "_dye";
            CraftingRecipe powder = recipes.find("minecraft:" + color + "_concrete_powder");
            assertEquals(Map.of("minecraft:sand", 4, "minecraft:gravel", 4, dye, 1),
                    powder.ingredients());
            assertEquals(8, powder.result().count());
            assertEquals(Map.of("minecraft:candle", 1, dye, 1),
                    recipes.find("minecraft:" + color + "_candle").ingredients());
            CraftingRecipe shulker = recipes.find("minecraft:" + color + "_shulker_box");
            assertEquals(Map.of("minecraft:undyed_shulker_box", 1, dye, 1), shulker.ingredients());
            assertEquals("minecraft:" + color + "_shulker_box", shulker.result().itemId());
        }
    }

    @Test
    void allDyeColorsHaveWoolCarpetGlassPaneAndTerracottaRecipes() {
        String[] colors = {"white", "orange", "magenta", "light_blue", "yellow", "lime",
                "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown",
                "green", "red", "black"};
        for (String color : colors) {
            String dye = "minecraft:" + color + "_dye";
            String glass = "minecraft:" + color + "_stained_glass";
            assertNotNull(recipes.find("minecraft:" + color + "_stained_glass"));
            assertEquals(Map.of("minecraft:glass", 8, dye, 1),
                    recipes.find("minecraft:" + color + "_stained_glass").ingredients());
            assertEquals(16, recipes.find("minecraft:" + color + "_stained_glass_pane").result().count());
            assertEquals(Map.of(glass, 6),
                    recipes.find("minecraft:" + color + "_stained_glass_pane").ingredients());
            assertEquals(Map.of("minecraft:hardened_clay", 8, dye, 1),
                    recipes.find("minecraft:" + color + "_terracotta").ingredients());
            if (!color.equals("white")) {
                assertEquals(Map.of("minecraft:white_wool", 1, dye, 1),
                        recipes.find("minecraft:" + color + "_wool_from_dye").ingredients());
                assertEquals(3, recipes.find("minecraft:" + color + "_carpet_from_wool").result().count());
            }
        }
    }

    @Test
    void farmingFoodAndGoldenConsumableRecipesAreRegistered() {
        assertEquals(Map.of("minecraft:sugar_cane", 1),
                recipes.find("minecraft:sugar_from_sugar_cane").ingredients());
        assertEquals(Map.of("minecraft:wheat", 2, "minecraft:cocoa_beans", 1),
                recipes.find("minecraft:cookie").ingredients());
        assertEquals(8, recipes.find("minecraft:cookie").result().count());
        assertEquals(Map.of("minecraft:pumpkin", 1, "minecraft:sugar", 1, "minecraft:egg", 1),
                recipes.find("minecraft:pumpkin_pie").ingredients());
        assertEquals(Map.of("minecraft:brown_mushroom", 1, "minecraft:red_mushroom", 1,
                        "minecraft:bowl", 1),
                recipes.find("minecraft:mushroom_stew").ingredients());
        assertEquals(Map.of("minecraft:beetroot", 6, "minecraft:bowl", 1),
                recipes.find("minecraft:beetroot_soup").ingredients());
        assertEquals(Map.of("minecraft:cooked_rabbit", 1, "minecraft:carrot", 1,
                        "minecraft:baked_potato", 1, "minecraft:brown_mushroom", 1,
                        "minecraft:bowl", 1),
                recipes.find("minecraft:rabbit_stew").ingredients());
        assertEquals(Map.of("minecraft:apple", 1, "minecraft:gold_ingot", 8),
                recipes.find("minecraft:golden_apple").ingredients());
        assertEquals(Map.of("minecraft:carrot", 1, "minecraft:gold_nugget", 8),
                recipes.find("minecraft:golden_carrot").ingredients());
        assertEquals(Map.of("minecraft:melon_slice", 1, "minecraft:gold_nugget", 8),
                recipes.find("minecraft:glistering_melon_slice").ingredients());
    }

    @Test
    void farmingSeedsAndCompressedResourcesCanBeRecovered() {
        assertEquals(Map.of("minecraft:pumpkin", 1),
                recipes.find("minecraft:pumpkin_seeds").ingredients());
        assertEquals(4, recipes.find("minecraft:pumpkin_seeds").result().count());
        assertEquals(Map.of("minecraft:melon_slice", 1),
                recipes.find("minecraft:melon_seeds").ingredients());
        assertEquals(Map.of("minecraft:hay_block", 1),
                recipes.find("minecraft:wheat_from_hay_block").ingredients());
        assertEquals(9, recipes.find("minecraft:wheat_from_hay_block").result().count());
        assertEquals(Map.of("minecraft:nether_wart_block", 1),
                recipes.find("minecraft:nether_wart_from_block").ingredients());
        assertEquals(9, recipes.find("minecraft:nether_wart_from_block").result().count());
        assertEquals(Map.of("minecraft:clay", 1),
                recipes.find("minecraft:clay_balls_from_clay").ingredients());
        assertEquals(4, recipes.find("minecraft:clay_balls_from_clay").result().count());
        assertEquals(9, recipes.find("minecraft:dried_kelp_from_block").result().count());
        assertEquals(9, recipes.find("minecraft:bone_meal_from_bone_block").result().count());
        assertEquals(4, recipes.find("minecraft:honeycomb_from_block").result().count());
    }

    @Test
    void stoneMineralAndPurpurBuildingRecipesAreRegistered() {
        assertEquals(Map.of("minecraft:stone", 4),
                recipes.find("minecraft:stone_bricks").ingredients());
        assertEquals(4, recipes.find("minecraft:stone_bricks").result().count());
        assertEquals(Map.of("minecraft:stone_bricks", 1, "minecraft:vine", 1),
                recipes.find("minecraft:mossy_stone_bricks").ingredients());
        assertEquals(Map.of("minecraft:stone_brick_slab", 2),
                recipes.find("minecraft:chiseled_stone_bricks").ingredients());
        assertEquals(6, recipes.find("minecraft:stone_brick_slab").result().count());
        assertEquals(6, recipes.find("minecraft:stone_brick_wall").result().count());
        assertEquals(Map.of("minecraft:diorite", 1, "minecraft:quartz", 1),
                recipes.find("minecraft:granite").ingredients());
        assertEquals(Map.of("minecraft:granite", 4),
                recipes.find("minecraft:polished_granite").ingredients());
        assertEquals(Map.of("minecraft:cobblestone", 2, "minecraft:quartz", 2),
                recipes.find("minecraft:diorite").ingredients());
        assertEquals(Map.of("minecraft:diorite", 1, "minecraft:cobblestone", 1),
                recipes.find("minecraft:andesite").ingredients());
        assertEquals(Map.of("minecraft:quartz_block", 2),
                recipes.find("minecraft:quartz_pillar").ingredients());
        assertEquals(Map.of("minecraft:popped_chorus_fruit", 4),
                recipes.find("minecraft:purpur_block").ingredients());
        assertEquals(4, recipes.find("minecraft:purpur_block").result().count());
        assertEquals(6, recipes.find("minecraft:purpur_slab").result().count());
        assertEquals(Map.of("minecraft:purpur_slab", 2),
                recipes.find("minecraft:purpur_pillar").ingredients());

        for (String material : new String[] {"granite", "diorite", "andesite",
                "mossy_stone_brick"}) {
            String ingredient = material.equals("mossy_stone_brick") ? "mossy_stone_bricks" : material;
            CraftingRecipe stairs = recipes.find("minecraft:" + material + "_stairs");
            assertEquals(Map.of("minecraft:" + ingredient, 6), stairs.ingredients());
            assertEquals(4, stairs.result().count(), material + " stairs");
            CraftingRecipe slab = recipes.find("minecraft:" + material + "_slab");
            assertEquals(Map.of("minecraft:" + ingredient, 3), slab.ingredients());
            assertEquals(6, slab.result().count(), material + " slab");
            CraftingRecipe wall = recipes.find("minecraft:" + material + "_wall");
            assertEquals(Map.of("minecraft:" + ingredient, 6), wall.ingredients());
            assertEquals(6, wall.result().count(), material + " wall");
        }
        assertEquals(Map.of("minecraft:mossy_cobblestone", 6),
                recipes.find("minecraft:mossy_cobblestone_wall").ingredients());
        assertEquals(6, recipes.find("minecraft:mossy_cobblestone_wall").result().count());
    }

}
