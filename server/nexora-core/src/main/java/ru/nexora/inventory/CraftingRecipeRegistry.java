package ru.nexora.inventory;

import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.UUID;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Immutable recipe registry. The initial vanilla subset contains only verified items. */
public final class CraftingRecipeRegistry {
    private final Map<String, CraftingRecipe> byId;
    private final List<CraftingRecipe> ordered;

    public CraftingRecipeRegistry(List<CraftingRecipe> recipes) {
        Objects.requireNonNull(recipes, "recipes");
        Map<String, CraftingRecipe> index = new LinkedHashMap<>();
        for (CraftingRecipe recipe : recipes) {
            Objects.requireNonNull(recipe, "recipe");
            if (index.putIfAbsent(recipe.id(), recipe) != null) {
                throw new IllegalArgumentException("Duplicate crafting recipe ID: " + recipe.id());
            }
        }
        byId = Map.copyOf(index);
        List<CraftingRecipe> sorted = new ArrayList<>(index.values());
        sorted.sort(Comparator.comparing(CraftingRecipe::id));
        ordered = List.copyOf(sorted);
    }

    public static CraftingRecipeRegistry vanillaSubset() {
        List<CraftingRecipe> recipes = new ArrayList<>(List.of(
                new CraftingRecipe("minecraft:iron_nuggets_from_iron_ingot",
                        Map.of("minecraft:iron_ingot", 1),
                        new ItemStack("minecraft:iron_nugget", 9, 64)),
                new CraftingRecipe("minecraft:gold_nuggets_from_gold_ingot",
                        Map.of("minecraft:gold_ingot", 1),
                        new ItemStack("minecraft:gold_nugget", 9, 64)),
                new CraftingRecipe("minecraft:oak_planks_from_oak_log",
                        Map.of("minecraft:oak_log", 1),
                        new ItemStack("minecraft:oak_planks", 4, 64)),
                CraftingRecipe.shaped("minecraft:sticks_from_oak_planks",
                        List.of("P", "P"), Map.of('P', "minecraft:oak_planks"),
                        new ItemStack("minecraft:stick", 4, 64)),

                CraftingRecipe.shaped("minecraft:crafting_table_from_oak_planks",
                        List.of("PP", "PP"), Map.of('P', "minecraft:oak_planks"),
                        new ItemStack("minecraft:crafting_table", 1, 64)),

                // Leather armor.
                CraftingRecipe.shaped("minecraft:leather_helmet", List.of("LLL", "L L"),
                        Map.of('L', "minecraft:leather"), new ItemStack("minecraft:leather_helmet", 1, 1)),
                CraftingRecipe.shaped("minecraft:leather_chestplate", List.of("L L", "LLL", "LLL"),
                        Map.of('L', "minecraft:leather"), new ItemStack("minecraft:leather_chestplate", 1, 1)),
                CraftingRecipe.shaped("minecraft:leather_leggings", List.of("LLL", "L L", "L L"),
                        Map.of('L', "minecraft:leather"), new ItemStack("minecraft:leather_leggings", 1, 1)),
                CraftingRecipe.shaped("minecraft:leather_boots", List.of("L L", "L L"),
                        Map.of('L', "minecraft:leather"), new ItemStack("minecraft:leather_boots", 1, 1)),

                // Iron armor.
                CraftingRecipe.shaped("minecraft:iron_helmet", List.of("III", "I I"),
                        Map.of('I', "minecraft:iron_ingot"), new ItemStack("minecraft:iron_helmet", 1, 1)),
                CraftingRecipe.shaped("minecraft:iron_chestplate", List.of("I I", "III", "III"),
                        Map.of('I', "minecraft:iron_ingot"), new ItemStack("minecraft:iron_chestplate", 1, 1)),
                CraftingRecipe.shaped("minecraft:iron_leggings", List.of("III", "I I", "I I"),
                        Map.of('I', "minecraft:iron_ingot"), new ItemStack("minecraft:iron_leggings", 1, 1)),
                CraftingRecipe.shaped("minecraft:iron_boots", List.of("I I", "I I"),
                        Map.of('I', "minecraft:iron_ingot"), new ItemStack("minecraft:iron_boots", 1, 1)),

                // Golden armor.
                CraftingRecipe.shaped("minecraft:golden_helmet", List.of("GGG", "G G"),
                        Map.of('G', "minecraft:gold_ingot"), new ItemStack("minecraft:golden_helmet", 1, 1)),
                CraftingRecipe.shaped("minecraft:golden_chestplate", List.of("G G", "GGG", "GGG"),
                        Map.of('G', "minecraft:gold_ingot"), new ItemStack("minecraft:golden_chestplate", 1, 1)),
                CraftingRecipe.shaped("minecraft:golden_leggings", List.of("GGG", "G G", "G G"),
                        Map.of('G', "minecraft:gold_ingot"), new ItemStack("minecraft:golden_leggings", 1, 1)),
                CraftingRecipe.shaped("minecraft:golden_boots", List.of("G G", "G G"),
                        Map.of('G', "minecraft:gold_ingot"), new ItemStack("minecraft:golden_boots", 1, 1)),

                // Diamond armor.
                CraftingRecipe.shaped("minecraft:diamond_helmet", List.of("DDD", "D D"),
                        Map.of('D', "minecraft:diamond"), new ItemStack("minecraft:diamond_helmet", 1, 1)),
                CraftingRecipe.shaped("minecraft:diamond_chestplate", List.of("D D", "DDD", "DDD"),
                        Map.of('D', "minecraft:diamond"), new ItemStack("minecraft:diamond_chestplate", 1, 1)),
                CraftingRecipe.shaped("minecraft:diamond_leggings", List.of("DDD", "D D", "D D"),
                        Map.of('D', "minecraft:diamond"), new ItemStack("minecraft:diamond_leggings", 1, 1)),
                CraftingRecipe.shaped("minecraft:diamond_boots", List.of("D D", "D D"),
                        Map.of('D', "minecraft:diamond"), new ItemStack("minecraft:diamond_boots", 1, 1)),

                CraftingRecipe.shaped("minecraft:shield", List.of("PIP", "PPP", " P "),
                        Map.of('P', "minecraft:oak_planks", 'I', "minecraft:iron_ingot"),
                        new ItemStack("minecraft:shield", 1, 1)),
                CraftingRecipe.shaped("minecraft:bread", List.of("WWW"),
                        Map.of('W', "minecraft:wheat"), new ItemStack("minecraft:bread", 1, 64))
        ));
        addSurvivalRecipes(recipes);
        return new CraftingRecipeRegistry(recipes);
    }

    private static void addSurvivalRecipes(List<CraftingRecipe> recipes) {
        String[] materials = {"wooden", "stone", "iron", "golden", "diamond"};
        String[] ingredients = {"oak_planks", "cobblestone", "iron_ingot", "gold_ingot", "diamond"};
        for (int i = 0; i < materials.length; i++) {
            String material = "minecraft:" + ingredients[i];
            addTool(recipes, materials[i] + "_pickaxe", List.of("MMM", " S ", " S "), material);
            addTool(recipes, materials[i] + "_axe", List.of("MM", "MS", " S"), material);
            addTool(recipes, materials[i] + "_shovel", List.of("M", "S", "S"), material);
            addTool(recipes, materials[i] + "_hoe", List.of("MM", " S", " S"), material);
            addTool(recipes, materials[i] + "_sword", List.of("M", "M", "S"), material);
        }
        recipes.add(CraftingRecipe.shaped("minecraft:furnace", List.of("CCC", "C C", "CCC"),
                Map.of('C', "minecraft:cobblestone"), new ItemStack("minecraft:furnace", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:chest", List.of("PPP", "P P", "PPP"),
                Map.of('P', "minecraft:oak_planks"), new ItemStack("minecraft:chest", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:torch", List.of("C", "S"),
                Map.of('C', "minecraft:coal", 'S', "minecraft:stick"), new ItemStack("minecraft:torch", 4, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:oak_boat", List.of("P P", "PPP"),
                Map.of('P', "minecraft:oak_planks"), new ItemStack("minecraft:oak_boat", 1, 1)));
        recipes.add(CraftingRecipe.shaped("minecraft:oak_door", List.of("PP", "PP", "PP"),
                Map.of('P', "minecraft:oak_planks"), new ItemStack("minecraft:wooden_door", 3, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:oak_trapdoor", List.of("PPP", "PPP"),
                Map.of('P', "minecraft:oak_planks"), new ItemStack("minecraft:trapdoor", 2, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:ladder", List.of("S S", "SSS", "S S"),
                Map.of('S', "minecraft:stick"), new ItemStack("minecraft:ladder", 3, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:bow", List.of(" TS", "T S", " TS"),
                Map.of('T', "minecraft:stick", 'S', "minecraft:string"), new ItemStack("minecraft:bow", 1, 1)));
        addWoodFamilyRecipes(recipes);
        addWoodDecorationRecipes(recipes);
        addWoodUtilityRecipes(recipes);
        addProgressionRecipes(recipes);
        addResourceAndCopperRecipes(recipes);
        addColorDecorationRecipes(recipes);
        addAdvancedUtilityRecipes(recipes);
        addFoodAndGoldenRecipes(recipes);
        addFarmingAndStorageRecipes(recipes);
        addStoneAndEndBuildingRecipes(recipes);
    }


    /**
     * Registers the survival wood-family recipes using Bedrock's concrete item identifiers.
     * Each family gets its own recipe ID so the client can distinguish otherwise identical layouts.
     */
    private static void addWoodFamilyRecipes(List<CraftingRecipe> recipes) {
        String[] families = {
                "oak", "spruce", "birch", "jungle", "acacia", "dark_oak",
                "mangrove", "cherry", "pale_oak", "bamboo", "crimson", "warped"
        };
        for (String wood : families) {
            String planks = "minecraft:" + wood + "_planks";
            if (!wood.equals("oak")) {
                recipes.add(new CraftingRecipe("minecraft:" + wood + "_planks_from_log",
                        Map.of("minecraft:" + (wood.equals("crimson") || wood.equals("warped")
                                ? wood + "_stem" : wood.equals("bamboo") ? "bamboo_block" : wood + "_log"), 1),
                        new ItemStack(planks, wood.equals("bamboo") ? 2 : 4, 64)));
                recipes.add(CraftingRecipe.shaped("minecraft:sticks_from_" + wood + "_planks",
                        List.of("P", "P"), Map.of('P', planks), new ItemStack("minecraft:stick", 4, 64)));
                recipes.add(CraftingRecipe.shaped("minecraft:crafting_table_from_" + wood + "_planks",
                        List.of("PP", "PP"), Map.of('P', planks),
                        new ItemStack("minecraft:crafting_table", 1, 64)));
                recipes.add(CraftingRecipe.shaped("minecraft:chest_from_" + wood + "_planks",
                        List.of("PPP", "P P", "PPP"), Map.of('P', planks),
                        new ItemStack("minecraft:chest", 1, 64)));
                addWoodenToolAlternatives(recipes, wood, planks);
            }
            if (wood.equals("bamboo")) {
                recipes.add(CraftingRecipe.shaped("minecraft:bamboo_raft",
                        List.of("P P", "PPP"), Map.of('P', planks),
                        new ItemStack("minecraft:bamboo_raft", 1, 1)));
            } else if (!wood.equals("oak") && !wood.equals("crimson") && !wood.equals("warped")) {
                recipes.add(CraftingRecipe.shaped("minecraft:" + wood + "_boat",
                        List.of("P P", "PPP"), Map.of('P', planks),
                        new ItemStack("minecraft:" + wood + "_boat", 1, 1)));
            }
            if (!wood.equals("oak")) {
                recipes.add(CraftingRecipe.shaped("minecraft:" + wood + "_door",
                        List.of("PP", "PP", "PP"), Map.of('P', planks),
                        new ItemStack("minecraft:" + wood + "_door", 3, 64)));
                recipes.add(CraftingRecipe.shaped("minecraft:" + wood + "_trapdoor",
                        List.of("PPP", "PPP"), Map.of('P', planks),
                        new ItemStack("minecraft:" + wood + "_trapdoor", 2, 64)));
            }
        }
    }


    /** Common wood building blocks and redstone components for every Bedrock wood family. */
    private static void addWoodDecorationRecipes(List<CraftingRecipe> recipes) {
        String[] families = {
                "oak", "spruce", "birch", "jungle", "acacia", "dark_oak",
                "mangrove", "cherry", "pale_oak", "bamboo", "crimson", "warped"
        };
        for (String wood : families) {
            String planks = "minecraft:" + wood + "_planks";
            String prefix = "minecraft:" + wood + "_";
            recipes.add(CraftingRecipe.shaped(prefix + "stairs",
                    List.of("P  ", "PP ", "PPP"), Map.of('P', planks),
                    new ItemStack(prefix + "stairs", 6, 64)));
            recipes.add(CraftingRecipe.shaped(prefix + "slab",
                    List.of("PPP"), Map.of('P', planks),
                    new ItemStack(prefix + "slab", 6, 64)));
            recipes.add(CraftingRecipe.shaped(prefix + "fence",
                    List.of("PSP", "PSP"), Map.of('P', planks, 'S', "minecraft:stick"),
                    new ItemStack(prefix + "fence", 3, 64)));
            String gateId = wood.equals("oak") ? "minecraft:fence_gate" : prefix + "fence_gate";
            recipes.add(CraftingRecipe.shaped(prefix + "fence_gate",
                    List.of("SPS", "SPS"), Map.of('P', planks, 'S', "minecraft:stick"),
                    new ItemStack(gateId, 1, 64)));
            String buttonId = wood.equals("oak") ? "minecraft:wooden_button" : prefix + "button";
            recipes.add(CraftingRecipe.shaped(prefix + "button",
                    List.of("P"), Map.of('P', planks), new ItemStack(buttonId, 1, 64)));
            String plateId = wood.equals("oak") ? "minecraft:wooden_pressure_plate" : prefix + "pressure_plate";
            recipes.add(CraftingRecipe.shaped(prefix + "pressure_plate",
                    List.of("PP"), Map.of('P', planks), new ItemStack(plateId, 1, 64)));
            recipes.add(CraftingRecipe.shaped(prefix + "sign",
                    List.of("PPP", "PPP", " S "), Map.of('P', planks, 'S', "minecraft:stick"),
                    new ItemStack(prefix + "sign", 3, 16)));
        }
    }

    /** Utility workstations and storage recipes accept planks from every supported wood family. */
    private static void addWoodUtilityRecipes(List<CraftingRecipe> recipes) {
        String[] families = {
                "oak", "spruce", "birch", "jungle", "acacia", "dark_oak",
                "mangrove", "cherry", "pale_oak", "bamboo", "crimson", "warped"
        };
        for (String wood : families) {
            String planks = "minecraft:" + wood + "_planks";
            String slab = "minecraft:" + wood + "_slab";
            String suffix = "_from_" + wood + "_planks";
            recipes.add(CraftingRecipe.shaped("minecraft:barrel" + suffix,
                    List.of("PSP", "P P", "PSP"), Map.of('P', planks, 'S', slab),
                    new ItemStack("minecraft:barrel", 1, 64)));
            recipes.add(CraftingRecipe.shaped("minecraft:composter" + suffix,
                    List.of("SSS", "S S", "S S"), Map.of('S', slab),
                    new ItemStack("minecraft:composter", 1, 64)));
            recipes.add(CraftingRecipe.shaped("minecraft:cartography_table" + suffix,
                    List.of("HH", "PP", "PP"), Map.of('P', planks, 'H', "minecraft:paper"),
                    new ItemStack("minecraft:cartography_table", 1, 64)));
            recipes.add(CraftingRecipe.shaped("minecraft:fletching_table" + suffix,
                    List.of("FF", "PP", "PP"), Map.of('P', planks, 'F', "minecraft:flint"),
                    new ItemStack("minecraft:fletching_table", 1, 64)));
            recipes.add(CraftingRecipe.shaped("minecraft:loom" + suffix,
                    List.of("SS", "PP"), Map.of('S', "minecraft:string", 'P', planks),
                    new ItemStack("minecraft:loom", 1, 64)));
            recipes.add(CraftingRecipe.shaped("minecraft:jukebox" + suffix,
                    List.of("PPP", "PDP", "PPP"), Map.of('P', planks, 'D', "minecraft:diamond"),
                    new ItemStack("minecraft:jukebox", 1, 64)));
        }
    }

    /** Common utility stations and progression blocks using the Bedrock 1.26 item palette. */
    private static void addProgressionRecipes(List<CraftingRecipe> recipes) {
        recipes.add(CraftingRecipe.shaped("minecraft:bookshelf",
                List.of("PPP", "BBB", "PPP"),
                Map.of('P', "minecraft:oak_planks", 'B', "minecraft:book"),
                new ItemStack("minecraft:bookshelf", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:lectern",
                List.of("SSS", " B ", " S "),
                Map.of('S', "minecraft:oak_slab", 'B', "minecraft:bookshelf"),
                new ItemStack("minecraft:lectern", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:grindstone",
                List.of("SLS", "P P"),
                Map.of('S', "minecraft:stick", 'L', "minecraft:stone_block_slab", 'P', "minecraft:oak_planks"),
                new ItemStack("minecraft:grindstone", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:smithing_table",
                List.of("II", "PP", "PP"),
                Map.of('I', "minecraft:iron_ingot", 'P', "minecraft:oak_planks"),
                new ItemStack("minecraft:smithing_table", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:campfire",
                List.of(" S ", "SCS", "LLL"),
                Map.of('S', "minecraft:stick", 'C', "minecraft:coal", 'L', "minecraft:oak_log"),
                new ItemStack("minecraft:campfire", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:lantern",
                List.of("NNN", "NTN", "NNN"),
                Map.of('N', "minecraft:iron_nugget", 'T', "minecraft:torch"),
                new ItemStack("minecraft:lantern", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:stonecutter",
                List.of(" I ", "SSS"),
                Map.of('I', "minecraft:iron_ingot", 'S', "minecraft:stone"),
                new ItemStack("minecraft:stonecutter", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:anvil",
                List.of("BBB", " I ", " I "),
                Map.of('B', "minecraft:iron_block", 'I', "minecraft:iron_ingot"),
                new ItemStack("minecraft:anvil", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:brewing_stand",
                List.of(" B ", "CCC"),
                Map.of('B', "minecraft:blaze_rod", 'C', "minecraft:cobblestone"),
                new ItemStack("minecraft:brewing_stand", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:enchanting_table",
                List.of(" B ", "DOD", "OOO"),
                Map.of('B', "minecraft:book", 'D', "minecraft:diamond", 'O', "minecraft:obsidian"),
                new ItemStack("minecraft:enchanting_table", 1, 64)));

        // Paper, books, containers and basic exploration equipment.
        recipes.add(new CraftingRecipe("minecraft:paper",
                Map.of("minecraft:sugar_cane", 3), new ItemStack("minecraft:paper", 3, 64)));
        recipes.add(new CraftingRecipe("minecraft:book",
                Map.of("minecraft:paper", 3, "minecraft:leather", 1), new ItemStack("minecraft:book", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:glass_bottle",
                List.of("G G", " G "), Map.of('G', "minecraft:glass"),
                new ItemStack("minecraft:glass_bottle", 3, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:bucket",
                List.of("I I", " I "), Map.of('I', "minecraft:iron_ingot"),
                new ItemStack("minecraft:bucket", 1, 16)));
        recipes.add(CraftingRecipe.shaped("minecraft:compass",
                List.of(" I ", "IRI", " I "),
                Map.of('I', "minecraft:iron_ingot", 'R', "minecraft:redstone"),
                new ItemStack("minecraft:compass", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:clock",
                List.of(" G ", "GRG", " G "),
                Map.of('G', "minecraft:gold_ingot", 'R', "minecraft:redstone"),
                new ItemStack("minecraft:clock", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:empty_map",
                List.of("PPP", "PCP", "PPP"),
                Map.of('P', "minecraft:paper", 'C', "minecraft:compass"),
                new ItemStack("minecraft:empty_map", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:fishing_rod",
                List.of("  S", " ST", "S T"),
                Map.of('S', "minecraft:stick", 'T', "minecraft:string"),
                new ItemStack("minecraft:fishing_rod", 1, 1)));
        recipes.add(CraftingRecipe.shaped("minecraft:shears",
                List.of(" I", "I "),
                Map.of('I', "minecraft:iron_ingot"), new ItemStack("minecraft:shears", 1, 1)));
        recipes.add(CraftingRecipe.shaped("minecraft:flint_and_steel",
                List.of("F ", " I"),
                Map.of('F', "minecraft:flint", 'I', "minecraft:iron_ingot"),
                new ItemStack("minecraft:flint_and_steel", 1, 1)));
        recipes.add(CraftingRecipe.shaped("minecraft:lead",
                List.of("SS ", "SLS", "  S"),
                Map.of('S', "minecraft:string", 'L', "minecraft:slime_ball"),
                new ItemStack("minecraft:lead", 2, 64)));

        // Rail transport and redstone components.
        recipes.add(CraftingRecipe.shaped("minecraft:rail",
                List.of("I I", "ISI", "I I"),
                Map.of('I', "minecraft:iron_ingot", 'S', "minecraft:stick"),
                new ItemStack("minecraft:rail", 16, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:golden_rail",
                List.of("G G", "GRG", "GSG"),
                Map.of('G', "minecraft:gold_ingot", 'R', "minecraft:redstone", 'S', "minecraft:stick"),
                new ItemStack("minecraft:golden_rail", 6, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:detector_rail",
                List.of("I I", "IPI", "IRI"),
                Map.of('I', "minecraft:iron_ingot", 'P', "minecraft:stone_pressure_plate",
                        'R', "minecraft:redstone"),
                new ItemStack("minecraft:detector_rail", 6, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:hopper",
                List.of("I I", "ICI", " I "),
                Map.of('I', "minecraft:iron_ingot", 'C', "minecraft:chest"),
                new ItemStack("minecraft:hopper", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:piston",
                List.of("PPP", "CIC", "CRC"),
                Map.of('P', "minecraft:oak_planks", 'C', "minecraft:cobblestone",
                        'I', "minecraft:iron_ingot", 'R', "minecraft:redstone"),
                new ItemStack("minecraft:piston", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:sticky_piston",
                List.of("S", "P"), Map.of('S', "minecraft:slime_ball", 'P', "minecraft:piston"),
                new ItemStack("minecraft:sticky_piston", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:lever",
                List.of("S", "C"), Map.of('S', "minecraft:stick", 'C', "minecraft:cobblestone"),
                new ItemStack("minecraft:lever", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:redstone_torch",
                List.of("R", "S"), Map.of('R', "minecraft:redstone", 'S', "minecraft:stick"),
                new ItemStack("minecraft:redstone_torch", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:repeater",
                List.of("   ", "TRT", "SSS"),
                Map.of('T', "minecraft:redstone_torch", 'R', "minecraft:redstone", 'S', "minecraft:stone"),
                new ItemStack("minecraft:repeater", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:comparator",
                List.of(" T ", "TQT", "SSS"),
                Map.of('T', "minecraft:redstone_torch", 'Q', "minecraft:quartz", 'S', "minecraft:stone"),
                new ItemStack("minecraft:comparator", 1, 64)));

        // Decoration and redstone utility blocks.
        recipes.add(CraftingRecipe.shaped("minecraft:painting",
                List.of("SSS", "SWS", "SSS"),
                Map.of('S', "minecraft:stick", 'W', "minecraft:white_wool"),
                new ItemStack("minecraft:painting", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:flower_pot",
                List.of("B B", " B "),
                Map.of('B', "minecraft:brick"), new ItemStack("minecraft:flower_pot", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:armor_stand",
                List.of(" S ", "SSS", "SLS"),
                Map.of('S', "minecraft:stick", 'L', "minecraft:stone_block_slab"),
                new ItemStack("minecraft:armor_stand", 1, 16)));
        recipes.add(CraftingRecipe.shaped("minecraft:tnt",
                List.of("GSG", "SGS", "GSG"),
                Map.of('G', "minecraft:gunpowder", 'S', "minecraft:sand"),
                new ItemStack("minecraft:tnt", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:dispenser",
                List.of("CCC", "CBC", "CRC"),
                Map.of('C', "minecraft:cobblestone", 'B', "minecraft:bow", 'R', "minecraft:redstone"),
                new ItemStack("minecraft:dispenser", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:dropper",
                List.of("CCC", "CRC", "CCC"),
                Map.of('C', "minecraft:cobblestone", 'R', "minecraft:redstone"),
                new ItemStack("minecraft:dropper", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:observer",
                List.of("CCC", "RRQ", "CCC"),
                Map.of('C', "minecraft:cobblestone", 'R', "minecraft:redstone", 'Q', "minecraft:quartz"),
                new ItemStack("minecraft:observer", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:daylight_detector",
                List.of("GGG", "QQQ", "SSS"),
                Map.of('G', "minecraft:glass", 'Q', "minecraft:quartz", 'S', "minecraft:oak_slab"),
                new ItemStack("minecraft:daylight_detector", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:target",
                List.of(" R ", "RHR", " R "),
                Map.of('R', "minecraft:redstone", 'H', "minecraft:hay_block"),
                new ItemStack("minecraft:target", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:trapped_chest",
                List.of("C", "T"),
                Map.of('C', "minecraft:chest", 'T', "minecraft:tripwire_hook"),
                new ItemStack("minecraft:trapped_chest", 1, 64)));

        // Minecart progression and portable transport.
        recipes.add(CraftingRecipe.shaped("minecraft:minecart",
                List.of("I I", "III"), Map.of('I', "minecraft:iron_ingot"),
                new ItemStack("minecraft:minecart", 1, 1)));
        recipes.add(new CraftingRecipe("minecraft:chest_minecart",
                Map.of("minecraft:minecart", 1, "minecraft:chest", 1),
                new ItemStack("minecraft:chest_minecart", 1, 1)));
        recipes.add(new CraftingRecipe("minecraft:tnt_minecart",
                Map.of("minecraft:minecart", 1, "minecraft:tnt", 1),
                new ItemStack("minecraft:tnt_minecart", 1, 1)));
        recipes.add(new CraftingRecipe("minecraft:hopper_minecart",
                Map.of("minecraft:minecart", 1, "minecraft:hopper", 1),
                new ItemStack("minecraft:hopper_minecart", 1, 1)));

        // Ranged equipment, ammunition and construction utility.
        // The shield recipe is already part of the base vanilla subset.
        recipes.add(CraftingRecipe.shaped("minecraft:crossbow",
                List.of(" TS", "SHS", " I "),
                Map.of('T', "minecraft:string", 'S', "minecraft:stick",
                        'H', "minecraft:tripwire_hook", 'I', "minecraft:iron_ingot"),
                new ItemStack("minecraft:crossbow", 1, 1)));
        recipes.add(CraftingRecipe.shaped("minecraft:arrow",
                List.of("F", "S", "T"),
                Map.of('F', "minecraft:flint", 'S', "minecraft:stick", 'T', "minecraft:feather"),
                new ItemStack("minecraft:arrow", 4, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:firework_rocket",
                List.of("G", "P"),
                Map.of('G', "minecraft:gunpowder", 'P', "minecraft:paper"),
                new ItemStack("minecraft:firework_rocket", 3, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:scaffolding",
                List.of("BSB", "B B", "B B"),
                Map.of('B', "minecraft:bamboo", 'S', "minecraft:string"),
                new ItemStack("minecraft:scaffolding", 6, 64)));

        // Late-game utility and decorative blocks.
        recipes.add(CraftingRecipe.shaped("minecraft:ender_chest",
                List.of("OOO", "OEO", "OOO"),
                Map.of('O', "minecraft:obsidian", 'E', "minecraft:ender_eye"),
                new ItemStack("minecraft:ender_chest", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:end_crystal",
                List.of("GGG", "GEG", "GTG"),
                Map.of('G', "minecraft:glass", 'E', "minecraft:ender_eye",
                        'T', "minecraft:ghast_tear"),
                new ItemStack("minecraft:end_crystal", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:beacon",
                List.of("GGG", "GNG", "OOO"),
                Map.of('G', "minecraft:glass", 'N', "minecraft:nether_star",
                        'O', "minecraft:obsidian"),
                new ItemStack("minecraft:beacon", 1, 64)));
    }


    /** Resource compression, alchemy ingredients, copper utility and late-game blocks. */
    private static void addResourceAndCopperRecipes(List<CraftingRecipe> recipes) {
        recipes.add(new CraftingRecipe("minecraft:white_wool_from_string",
                Map.of("minecraft:string", 4), new ItemStack("minecraft:white_wool", 1, 64)));
        recipes.add(new CraftingRecipe("minecraft:white_carpet_from_wool",
                Map.of("minecraft:white_wool", 2), new ItemStack("minecraft:white_carpet", 3, 64)));
        recipes.add(new CraftingRecipe("minecraft:honeycomb_block",
                Map.of("minecraft:honeycomb", 4), new ItemStack("minecraft:honeycomb_block", 1, 64)));
        recipes.add(new CraftingRecipe("minecraft:blaze_powder",
                Map.of("minecraft:blaze_rod", 1), new ItemStack("minecraft:blaze_powder", 2, 64)));
        recipes.add(new CraftingRecipe("minecraft:magma_cream",
                Map.of("minecraft:blaze_powder", 1, "minecraft:slime_ball", 1),
                new ItemStack("minecraft:magma_cream", 1, 64)));
        recipes.add(new CraftingRecipe("minecraft:fermented_spider_eye",
                Map.of("minecraft:spider_eye", 1, "minecraft:brown_mushroom", 1, "minecraft:sugar", 1),
                new ItemStack("minecraft:fermented_spider_eye", 1, 64)));
        recipes.add(new CraftingRecipe("minecraft:ender_eye",
                Map.of("minecraft:blaze_powder", 1, "minecraft:ender_pearl", 1),
                new ItemStack("minecraft:ender_eye", 1, 64)));
        recipes.add(new CraftingRecipe("minecraft:glowstone",
                Map.of("minecraft:glowstone_dust", 4), new ItemStack("minecraft:glowstone", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:fire_charge",
                List.of("G", "C", "B"),
                Map.of('G', "minecraft:gunpowder", 'C', "minecraft:coal", 'B', "minecraft:blaze_powder"),
                new ItemStack("minecraft:fire_charge", 3, 64)));

        // Natural dye sources and basic color mixing.
        recipes.add(new CraftingRecipe("minecraft:bone_meal_from_bone",
                Map.of("minecraft:bone", 1), new ItemStack("minecraft:bone_meal", 3, 64)));
        recipes.add(new CraftingRecipe("minecraft:white_dye_from_bone_meal",
                Map.of("minecraft:bone_meal", 1), new ItemStack("minecraft:white_dye", 1, 64)));
        recipes.add(new CraftingRecipe("minecraft:black_dye_from_ink_sac",
                Map.of("minecraft:ink_sac", 1), new ItemStack("minecraft:black_dye", 1, 64)));
        recipes.add(new CraftingRecipe("minecraft:brown_dye_from_cocoa_beans",
                Map.of("minecraft:cocoa_beans", 1), new ItemStack("minecraft:brown_dye", 1, 64)));
        recipes.add(new CraftingRecipe("minecraft:blue_dye_from_lapis",
                Map.of("minecraft:lapis_lazuli", 1), new ItemStack("minecraft:blue_dye", 1, 64)));
        String[][] flowerDyes = {
                {"poppy", "red_dye", "1"}, {"red_tulip", "red_dye", "1"},
                {"orange_tulip", "orange_dye", "1"}, {"dandelion", "yellow_dye", "1"},
                {"sunflower", "yellow_dye", "2"}, {"blue_orchid", "light_blue_dye", "1"},
                {"allium", "magenta_dye", "1"}, {"lilac", "magenta_dye", "2"},
                {"azure_bluet", "light_gray_dye", "1"}, {"oxeye_daisy", "light_gray_dye", "1"},
                {"white_tulip", "light_gray_dye", "1"}, {"lily_of_the_valley", "white_dye", "1"},
                {"pink_tulip", "pink_dye", "1"}, {"peony", "pink_dye", "2"},
                {"cornflower", "blue_dye", "1"}, {"rose_bush", "red_dye", "2"}
        };
        for (String[] flower : flowerDyes) {
            recipes.add(new CraftingRecipe("minecraft:" + flower[0] + "_to_" + flower[1],
                    Map.of("minecraft:" + flower[0], 1),
                    new ItemStack("minecraft:" + flower[1], Integer.parseInt(flower[2]), 64)));
        }
        recipes.add(new CraftingRecipe("minecraft:orange_dye_from_mixing",
                Map.of("minecraft:red_dye", 1, "minecraft:yellow_dye", 1),
                new ItemStack("minecraft:orange_dye", 2, 64)));
        recipes.add(new CraftingRecipe("minecraft:purple_dye_from_mixing",
                Map.of("minecraft:red_dye", 1, "minecraft:blue_dye", 1),
                new ItemStack("minecraft:purple_dye", 2, 64)));
        recipes.add(new CraftingRecipe("minecraft:cyan_dye_from_mixing",
                Map.of("minecraft:blue_dye", 1, "minecraft:green_dye", 1),
                new ItemStack("minecraft:cyan_dye", 2, 64)));
        recipes.add(new CraftingRecipe("minecraft:light_blue_dye_from_mixing",
                Map.of("minecraft:blue_dye", 1, "minecraft:white_dye", 1),
                new ItemStack("minecraft:light_blue_dye", 2, 64)));
        recipes.add(new CraftingRecipe("minecraft:lime_dye_from_mixing",
                Map.of("minecraft:green_dye", 1, "minecraft:white_dye", 1),
                new ItemStack("minecraft:lime_dye", 2, 64)));
        recipes.add(new CraftingRecipe("minecraft:pink_dye_from_mixing",
                Map.of("minecraft:red_dye", 1, "minecraft:white_dye", 1),
                new ItemStack("minecraft:pink_dye", 2, 64)));
        recipes.add(new CraftingRecipe("minecraft:gray_dye_from_mixing",
                Map.of("minecraft:black_dye", 1, "minecraft:white_dye", 1),
                new ItemStack("minecraft:gray_dye", 2, 64)));

        // Compact resource blocks.
        addCompressionRecipe(recipes, "redstone_block", "redstone", 9);
        addCompressionRecipe(recipes, "coal_block", "coal", 9);
        addCompressionRecipe(recipes, "iron_block", "iron_ingot", 9);
        addCompressionRecipe(recipes, "gold_block", "gold_ingot", 9);
        addCompressionRecipe(recipes, "diamond_block", "diamond", 9);
        addCompressionRecipe(recipes, "emerald_block", "emerald", 9);
        addCompressionRecipe(recipes, "lapis_block", "lapis_lazuli", 9);
        addCompressionRecipe(recipes, "netherite_block", "netherite_ingot", 9);
        addCompressionRecipe(recipes, "bone_block", "bone_meal", 9);
        addCompressionRecipe(recipes, "hay_block", "wheat", 9);
        addCompressionRecipe(recipes, "dried_kelp_block", "dried_kelp", 9);
        addCompressionRecipe(recipes, "copper_block", "copper_ingot", 9);
        addCompressionRecipe(recipes, "raw_iron_block", "raw_iron", 9);
        addCompressionRecipe(recipes, "raw_gold_block", "raw_gold", 9);
        addCompressionRecipe(recipes, "raw_copper_block", "raw_copper", 9);

        recipes.add(CraftingRecipe.shaped("minecraft:iron_door",
                List.of("II", "II", "II"), Map.of('I', "minecraft:iron_ingot"),
                new ItemStack("minecraft:iron_door", 3, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:iron_trapdoor",
                List.of("II", "II"), Map.of('I', "minecraft:iron_ingot"),
                new ItemStack("minecraft:iron_trapdoor", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:tripwire_hook",
                List.of("I", "S", "P"),
                Map.of('I', "minecraft:iron_ingot", 'S', "minecraft:stick", 'P', "minecraft:oak_planks"),
                new ItemStack("minecraft:tripwire_hook", 2, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:lightning_rod",
                List.of("C", "C", "C"), Map.of('C', "minecraft:copper_ingot"),
                new ItemStack("minecraft:lightning_rod", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:heavy_weighted_pressure_plate",
                List.of("II"), Map.of('I', "minecraft:iron_ingot"),
                new ItemStack("minecraft:heavy_weighted_pressure_plate", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:light_weighted_pressure_plate",
                List.of("GG"), Map.of('G', "minecraft:gold_ingot"),
                new ItemStack("minecraft:light_weighted_pressure_plate", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:crafter",
                List.of("III", "RCR", "IDI"),
                Map.of('I', "minecraft:iron_ingot", 'R', "minecraft:redstone",
                        'C', "minecraft:crafting_table", 'D', "minecraft:dropper"),
                new ItemStack("minecraft:crafter", 1, 64)));

        recipes.add(new CraftingRecipe("minecraft:quartz_block",
                Map.of("minecraft:quartz", 4), new ItemStack("minecraft:quartz_block", 1, 64)));
        recipes.add(new CraftingRecipe("minecraft:prismarine",
                Map.of("minecraft:prismarine_shard", 4), new ItemStack("minecraft:prismarine", 1, 64)));
        recipes.add(new CraftingRecipe("minecraft:prismarine_bricks",
                Map.of("minecraft:prismarine_shard", 9), new ItemStack("minecraft:prismarine_bricks", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:sea_lantern",
                List.of("PCP", "CCC", "PCP"),
                Map.of('P', "minecraft:prismarine_shard", 'C', "minecraft:prismarine_crystals"),
                new ItemStack("minecraft:sea_lantern", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:tinted_glass",
                List.of(" A ", "AGA", " A "),
                Map.of('A', "minecraft:amethyst_shard", 'G', "minecraft:glass"),
                new ItemStack("minecraft:tinted_glass", 2, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:respawn_anchor",
                List.of("CGC", "CGC", "CGC"),
                Map.of('G', "minecraft:glowstone", 'C', "minecraft:crying_obsidian"),
                new ItemStack("minecraft:respawn_anchor", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:conduit",
                List.of("SSS", "SHE", "SSS"),
                Map.of('S', "minecraft:nautilus_shell", 'H', "minecraft:heart_of_the_sea",
                        'E', "minecraft:nautilus_shell"),
                new ItemStack("minecraft:conduit", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:lodestone",
                List.of("CCC", "CNC", "CCC"),
                Map.of('C', "minecraft:chiseled_stone_bricks", 'N', "minecraft:netherite_ingot"),
                new ItemStack("minecraft:lodestone", 1, 64)));

        String[] chestBoats = {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak",
                "mangrove", "cherry", "pale_oak"};
        for (String wood : chestBoats) {
            String boat = "minecraft:" + wood + "_boat";
            String result = "minecraft:" + wood + "_chest_boat";
            recipes.add(new CraftingRecipe("minecraft:" + wood + "_chest_boat",
                    Map.of(boat, 1, "minecraft:chest", 1), new ItemStack(result, 1, 1)));
        }
    }


    /** Color variants use only concrete item identifiers present in Bedrock 1.26.60. */
    /** Additional portable utility, fireworks, and turtle progression recipes. */
    /** Food, farming products and golden consumables for the survival progression. */
    /** Stone, mineral and End building recipes available in the Bedrock survival palette. */
    private static void addStoneAndEndBuildingRecipes(List<CraftingRecipe> recipes) {
        recipes.add(new CraftingRecipe("minecraft:stone_bricks",
                Map.of("minecraft:stone", 4), new ItemStack("minecraft:stone_bricks", 4, 64)));
        recipes.add(new CraftingRecipe("minecraft:mossy_stone_bricks",
                Map.of("minecraft:stone_bricks", 1, "minecraft:vine", 1),
                new ItemStack("minecraft:mossy_stone_bricks", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:chiseled_stone_bricks",
                List.of("S", "S"), Map.of('S', "minecraft:stone_brick_slab"),
                new ItemStack("minecraft:chiseled_stone_bricks", 1, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:stone_brick_stairs",
                List.of("B  ", "BB ", "BBB"), Map.of('B', "minecraft:stone_bricks"),
                new ItemStack("minecraft:stone_brick_stairs", 4, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:stone_brick_slab",
                List.of("BBB"), Map.of('B', "minecraft:stone_bricks"),
                new ItemStack("minecraft:stone_brick_slab", 6, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:stone_brick_wall",
                List.of("BBB", "BBB"), Map.of('B', "minecraft:stone_bricks"),
                new ItemStack("minecraft:stone_brick_wall", 6, 64)));

        recipes.add(new CraftingRecipe("minecraft:granite",
                Map.of("minecraft:diorite", 1, "minecraft:quartz", 1),
                new ItemStack("minecraft:granite", 1, 64)));
        recipes.add(new CraftingRecipe("minecraft:polished_granite",
                Map.of("minecraft:granite", 4), new ItemStack("minecraft:polished_granite", 4, 64)));
        recipes.add(new CraftingRecipe("minecraft:diorite",
                Map.of("minecraft:cobblestone", 2, "minecraft:quartz", 2),
                new ItemStack("minecraft:diorite", 2, 64)));
        recipes.add(new CraftingRecipe("minecraft:polished_diorite",
                Map.of("minecraft:diorite", 4), new ItemStack("minecraft:polished_diorite", 4, 64)));
        recipes.add(new CraftingRecipe("minecraft:andesite",
                Map.of("minecraft:diorite", 1, "minecraft:cobblestone", 1),
                new ItemStack("minecraft:andesite", 2, 64)));
        recipes.add(new CraftingRecipe("minecraft:polished_andesite",
                Map.of("minecraft:andesite", 4), new ItemStack("minecraft:polished_andesite", 4, 64)));

        // Stone-family building variants share the same vanilla stair, slab and wall layouts.
        addStoneShapeVariants(recipes, "granite");
        addStoneShapeVariants(recipes, "diorite");
        addStoneShapeVariants(recipes, "andesite");
        addStoneShapeVariants(recipes, "mossy_stone_brick", "mossy_stone_bricks");
        recipes.add(CraftingRecipe.shaped("minecraft:mossy_cobblestone_wall",
                List.of("BBB", "BBB"), Map.of('B', "minecraft:mossy_cobblestone"),
                new ItemStack("minecraft:mossy_cobblestone_wall", 6, 64)));

        recipes.add(new CraftingRecipe("minecraft:quartz_pillar",
                Map.of("minecraft:quartz_block", 2), new ItemStack("minecraft:quartz_pillar", 2, 64)));
        recipes.add(new CraftingRecipe("minecraft:purpur_block",
                Map.of("minecraft:popped_chorus_fruit", 4), new ItemStack("minecraft:purpur_block", 4, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:purpur_stairs",
                List.of("P  ", "PP ", "PPP"), Map.of('P', "minecraft:purpur_block"),
                new ItemStack("minecraft:purpur_stairs", 4, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:purpur_slab",
                List.of("PPP"), Map.of('P', "minecraft:purpur_block"),
                new ItemStack("minecraft:purpur_slab", 6, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:purpur_pillar",
                List.of("S", "S"), Map.of('S', "minecraft:purpur_slab"),
                new ItemStack("minecraft:purpur_pillar", 1, 64)));
    }

    private static void addStoneShapeVariants(List<CraftingRecipe> recipes, String material) {
        addStoneShapeVariants(recipes, material, material);
    }

    private static void addStoneShapeVariants(
            List<CraftingRecipe> recipes, String material, String ingredientBlock
    ) {
        String block = "minecraft:" + ingredientBlock;
        recipes.add(CraftingRecipe.shaped("minecraft:" + material + "_stairs",
                List.of("B  ", "BB ", "BBB"), Map.of('B', block),
                new ItemStack("minecraft:" + material + "_stairs", 4, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:" + material + "_slab",
                List.of("BBB"), Map.of('B', block),
                new ItemStack("minecraft:" + material + "_slab", 6, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:" + material + "_wall",
                List.of("BBB", "BBB"), Map.of('B', block),
                new ItemStack("minecraft:" + material + "_wall", 6, 64)));
    }

    /** Reversible resource and farming recipes for common survival materials. */
    private static void addFarmingAndStorageRecipes(List<CraftingRecipe> recipes) {
        recipes.add(new CraftingRecipe("minecraft:pumpkin_seeds",
                Map.of("minecraft:pumpkin", 1), new ItemStack("minecraft:pumpkin_seeds", 4, 64)));
        recipes.add(new CraftingRecipe("minecraft:melon_seeds",
                Map.of("minecraft:melon_slice", 1), new ItemStack("minecraft:melon_seeds", 1, 64)));
        recipes.add(new CraftingRecipe("minecraft:wheat_from_hay_block",
                Map.of("minecraft:hay_block", 1), new ItemStack("minecraft:wheat", 9, 64)));
        recipes.add(new CraftingRecipe("minecraft:nether_wart_from_block",
                Map.of("minecraft:nether_wart_block", 1), new ItemStack("minecraft:nether_wart", 9, 64)));
        recipes.add(new CraftingRecipe("minecraft:clay_balls_from_clay",
                Map.of("minecraft:clay", 1), new ItemStack("minecraft:clay_ball", 4, 64)));
        recipes.add(new CraftingRecipe("minecraft:dried_kelp_from_block",
                Map.of("minecraft:dried_kelp_block", 1), new ItemStack("minecraft:dried_kelp", 9, 64)));
        recipes.add(new CraftingRecipe("minecraft:bone_meal_from_bone_block",
                Map.of("minecraft:bone_block", 1), new ItemStack("minecraft:bone_meal", 9, 64)));
        recipes.add(new CraftingRecipe("minecraft:honeycomb_from_block",
                Map.of("minecraft:honeycomb_block", 1), new ItemStack("minecraft:honeycomb", 4, 64)));
    }

    private static void addFoodAndGoldenRecipes(List<CraftingRecipe> recipes) {
        recipes.add(new CraftingRecipe("minecraft:sugar_from_sugar_cane",
                Map.of("minecraft:sugar_cane", 1), new ItemStack("minecraft:sugar", 1, 64)));
        recipes.add(new CraftingRecipe("minecraft:cookie",
                Map.of("minecraft:wheat", 2, "minecraft:cocoa_beans", 1),
                new ItemStack("minecraft:cookie", 8, 64)));
        recipes.add(new CraftingRecipe("minecraft:pumpkin_pie",
                Map.of("minecraft:pumpkin", 1, "minecraft:sugar", 1, "minecraft:egg", 1),
                new ItemStack("minecraft:pumpkin_pie", 1, 64)));
        recipes.add(new CraftingRecipe("minecraft:mushroom_stew",
                Map.of("minecraft:brown_mushroom", 1, "minecraft:red_mushroom", 1, "minecraft:bowl", 1),
                new ItemStack("minecraft:mushroom_stew", 1, 1)));
        recipes.add(new CraftingRecipe("minecraft:beetroot_soup",
                Map.of("minecraft:beetroot", 6, "minecraft:bowl", 1),
                new ItemStack("minecraft:beetroot_soup", 1, 1)));
        recipes.add(new CraftingRecipe("minecraft:rabbit_stew",
                Map.of("minecraft:cooked_rabbit", 1, "minecraft:carrot", 1,
                        "minecraft:baked_potato", 1, "minecraft:brown_mushroom", 1,
                        "minecraft:bowl", 1),
                new ItemStack("minecraft:rabbit_stew", 1, 1)));
        recipes.add(new CraftingRecipe("minecraft:golden_apple",
                Map.of("minecraft:apple", 1, "minecraft:gold_ingot", 8),
                new ItemStack("minecraft:golden_apple", 1, 64)));
        recipes.add(new CraftingRecipe("minecraft:golden_carrot",
                Map.of("minecraft:carrot", 1, "minecraft:gold_nugget", 8),
                new ItemStack("minecraft:golden_carrot", 1, 64)));
        recipes.add(new CraftingRecipe("minecraft:glistering_melon_slice",
                Map.of("minecraft:melon_slice", 1, "minecraft:gold_nugget", 8),
                new ItemStack("minecraft:glistering_melon_slice", 1, 64)));
    }

    private static void addAdvancedUtilityRecipes(List<CraftingRecipe> recipes) {
        recipes.add(new CraftingRecipe("minecraft:writable_book",
                Map.of("minecraft:book", 1, "minecraft:feather", 1, "minecraft:ink_sac", 1),
                new ItemStack("minecraft:writable_book", 1, 1)));
        recipes.add(CraftingRecipe.shaped("minecraft:end_rod",
                List.of("B", "C"),
                Map.of('B', "minecraft:blaze_rod", 'C', "minecraft:popped_chorus_fruit"),
                new ItemStack("minecraft:end_rod", 4, 64)));
        recipes.add(CraftingRecipe.shaped("minecraft:turtle_helmet",
                List.of("SSS", "S S"), Map.of('S', "minecraft:turtle_scute"),
                new ItemStack("minecraft:turtle_helmet", 1, 1)));

        String[] colors = {"white", "orange", "magenta", "light_blue", "yellow", "lime",
                "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown",
                "green", "red", "black"};
        for (String color : colors) {
            recipes.add(new CraftingRecipe("minecraft:firework_star_from_" + color + "_dye",
                    Map.of("minecraft:gunpowder", 1, "minecraft:" + color + "_dye", 1),
                    new ItemStack("minecraft:firework_star", 1, 64)));
        }
    }

    private static void addColorDecorationRecipes(List<CraftingRecipe> recipes) {
        String[] colors = {"white", "orange", "magenta", "light_blue", "yellow", "lime",
                "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown",
                "green", "red", "black"};
        recipes.add(CraftingRecipe.shaped("minecraft:candle",
                List.of("S", "H"), Map.of('S', "minecraft:string", 'H', "minecraft:honeycomb"),
                new ItemStack("minecraft:candle", 1, 64)));
        recipes.add(new CraftingRecipe("minecraft:shulker_box",
                Map.of("minecraft:chest", 1, "minecraft:shulker_shell", 2),
                new ItemStack("minecraft:undyed_shulker_box", 1, 1)));
        for (String color : colors) {
            String dye = "minecraft:" + color + "_dye";
            String wool = "minecraft:" + color + "_wool";
            String glass = "minecraft:" + color + "_stained_glass";
            String pane = "minecraft:" + color + "_stained_glass_pane";
            String terracotta = "minecraft:" + color + "_terracotta";
            if (!color.equals("white")) {
                recipes.add(new CraftingRecipe("minecraft:" + color + "_wool_from_dye",
                        Map.of("minecraft:white_wool", 1, dye, 1), new ItemStack(wool, 1, 64)));
                recipes.add(CraftingRecipe.shaped("minecraft:" + color + "_carpet_from_wool",
                        List.of("WW"), Map.of('W', wool), new ItemStack("minecraft:" + color + "_carpet", 3, 64)));
            }
            recipes.add(new CraftingRecipe("minecraft:" + color + "_stained_glass",
                    Map.of("minecraft:glass", 8, dye, 1), new ItemStack(glass, 8, 64)));
            recipes.add(new CraftingRecipe("minecraft:" + color + "_stained_glass_pane",
                    Map.of(glass, 6), new ItemStack(pane, 16, 64)));
            recipes.add(new CraftingRecipe("minecraft:" + color + "_terracotta",
                    Map.of("minecraft:hardened_clay", 8, dye, 1), new ItemStack(terracotta, 8, 64)));
            recipes.add(new CraftingRecipe("minecraft:" + color + "_concrete_powder",
                    Map.of("minecraft:sand", 4, "minecraft:gravel", 4, dye, 1),
                    new ItemStack("minecraft:" + color + "_concrete_powder", 8, 64)));
            recipes.add(new CraftingRecipe("minecraft:" + color + "_candle",
                    Map.of("minecraft:candle", 1, dye, 1),
                    new ItemStack("minecraft:" + color + "_candle", 1, 64)));
            recipes.add(new CraftingRecipe("minecraft:" + color + "_shulker_box",
                    Map.of("minecraft:undyed_shulker_box", 1, dye, 1),
                    new ItemStack("minecraft:" + color + "_shulker_box", 1, 1)));
        }
    }

    private static void addCompressionRecipe(
            List<CraftingRecipe> recipes, String output, String input, int count
    ) {
        recipes.add(new CraftingRecipe("minecraft:" + output,
                Map.of("minecraft:" + input, count), new ItemStack("minecraft:" + output, 1, 64)));
    }

    private static void addWoodenToolAlternatives(List<CraftingRecipe> recipes, String wood, String planks) {
        addWoodenTool(recipes, "pickaxe", wood, List.of("MMM", " S ", " S "), planks);
        addWoodenTool(recipes, "axe", wood, List.of("MM", "MS", " S"), planks);
        addWoodenTool(recipes, "shovel", wood, List.of("M", "S", "S"), planks);
        addWoodenTool(recipes, "hoe", wood, List.of("MM", " S", " S"), planks);
        addWoodenTool(recipes, "sword", wood, List.of("M", "M", "S"), planks);
    }

    private static void addWoodenTool(
            List<CraftingRecipe> recipes, String tool, String wood, List<String> pattern, String planks
    ) {
        String resultId = "minecraft:wooden_" + tool;
        recipes.add(CraftingRecipe.shaped("minecraft:wooden_" + tool + "_from_" + wood,
                pattern, Map.of('M', planks, 'S', "minecraft:stick"),
                new ItemStack(resultId, 1, 1)));
    }

    private static void addTool(List<CraftingRecipe> recipes, String name, List<String> pattern, String material) {
        String id = "minecraft:" + name;
        recipes.add(CraftingRecipe.shaped(id, pattern, Map.of('M', material, 'S', "minecraft:stick"),
                new ItemStack(id, 1, 1)));
    }

    public CraftingRecipe find(String id) {
        return byId.get(id);
    }

    public List<CraftingRecipe> recipes() {
        return ordered;
    }

    public CraftingRecipe findByUuid(UUID uuid) {
        if (uuid == null) return null;
        return ordered.stream().filter(recipe -> recipe.uuid().equals(uuid)).findFirst().orElse(null);
    }

    public int networkId(String recipeId) {
        for (int i = 0; i < ordered.size(); i++) {
            if (ordered.get(i).id().equals(recipeId)) return 1001 + i;
        }
        return 0;
    }

    public int size() {
        return byId.size();
    }
}
