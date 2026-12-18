package ru.nexora.inventory;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class FurnaceServiceTest {
    @Test
    void smeltsRawIronUsingFuelAndProducesAnIngot() {
        FurnaceService service = new FurnaceService();
        ContainerInventory furnace = new ContainerInventory(3);
        furnace.setSlot(FurnaceService.INPUT_SLOT, new ItemStack("minecraft:raw_iron", 1, 64));
        furnace.setSlot(FurnaceService.FUEL_SLOT, new ItemStack("minecraft:blaze_rod", 1, 64));

        FurnaceService.TickResult result = service.tick(4, 65, 8, furnace, 200);

        assertEquals(0, result.cookPercent()); // The 200-tick cooking cycle has completed.
        assertEquals(new ItemStack("minecraft:iron_ingot", 1, 64),
                furnace.getSlot(FurnaceService.OUTPUT_SLOT).orElseThrow());
        assertTrue(furnace.getSlot(FurnaceService.INPUT_SLOT).isEmpty());
        assertEquals(2200, result.burnTicksRemaining());
        assertEquals(0, result.cookProgress());
    }

    @Test
    void coalBurnsForEightSmeltingOperations() {
        FurnaceService service = new FurnaceService();
        ContainerInventory furnace = new ContainerInventory(3);
        furnace.setSlot(FurnaceService.INPUT_SLOT, new ItemStack("minecraft:raw_iron", 8, 64));
        furnace.setSlot(FurnaceService.FUEL_SLOT, new ItemStack("minecraft:coal", 1, 64));

        FurnaceService.TickResult result = service.tick(8, 64, 8, furnace, 1600);

        assertEquals(0, result.cookProgress());
        assertEquals(0, result.burnTicksRemaining());
        assertEquals(new ItemStack("minecraft:iron_ingot", 8, 64),
                furnace.getSlot(FurnaceService.OUTPUT_SLOT).orElseThrow());
        assertTrue(furnace.getSlot(FurnaceService.INPUT_SLOT).isEmpty());
        assertTrue(furnace.getSlot(FurnaceService.FUEL_SLOT).isEmpty());
    }

    @Test
    void preservesPartialProgressWhenFuelRunsOutAndCanRestoreIt() {
        FurnaceService first = new FurnaceService();
        ContainerInventory furnace = new ContainerInventory(3);
        furnace.setSlot(FurnaceService.INPUT_SLOT, new ItemStack("minecraft:potato", 1, 64));
        furnace.setSlot(FurnaceService.FUEL_SLOT, new ItemStack("minecraft:stick", 1, 64));

        FurnaceService.TickResult partial = first.tick(0, 64, 0, furnace, 100);
        assertEquals(50, partial.cookPercent());
        assertEquals(0, partial.burnTicksRemaining());

        FurnaceService.FurnaceStateSnapshot saved = first.snapshotState(0, 64, 0);
        FurnaceService restarted = new FurnaceService();
        restarted.restoreState(0, 64, 0, saved.burnTicksRemaining(), saved.cookProgress());
        furnace.setSlot(FurnaceService.FUEL_SLOT, new ItemStack("minecraft:blaze_rod", 1, 64));

        restarted.tick(0, 64, 0, furnace, 100);
        assertEquals(new ItemStack("minecraft:baked_potato", 1, 64),
                furnace.getSlot(FurnaceService.OUTPUT_SLOT).orElseThrow());
        assertTrue(furnace.getSlot(FurnaceService.INPUT_SLOT).isEmpty());
    }

    @Test
    void fuelContinuesBurningAfterInputIsRemoved() {
        FurnaceService service = new FurnaceService();
        ContainerInventory furnace = new ContainerInventory(3);
        furnace.setSlot(FurnaceService.INPUT_SLOT, new ItemStack("minecraft:raw_iron", 1, 64));
        furnace.setSlot(FurnaceService.FUEL_SLOT, new ItemStack("minecraft:coal", 1, 64));

        FurnaceService.TickResult started = service.tick(2, 64, 2, furnace, 50);
        assertEquals(1550, started.burnTicksRemaining());
        furnace.setSlot(FurnaceService.INPUT_SLOT, null);

        FurnaceService.TickResult idle = service.tick(2, 64, 2, furnace, 50);
        assertEquals(1500, idle.burnTicksRemaining());
        assertEquals(0, idle.cookProgress());
    }

    @Test
    void doesNotConsumeInputWhenOutputCannotAcceptSmeltedItem() {
        FurnaceService service = new FurnaceService();
        ContainerInventory furnace = new ContainerInventory(3);
        furnace.setSlot(FurnaceService.INPUT_SLOT, new ItemStack("minecraft:raw_gold", 1, 64));
        furnace.setSlot(FurnaceService.FUEL_SLOT, new ItemStack("minecraft:blaze_rod", 1, 64));
        furnace.setSlot(FurnaceService.OUTPUT_SLOT, new ItemStack("minecraft:iron_ingot", 64, 64));

        FurnaceService.TickResult result = service.tick(1, 2, 3, furnace, 200);

        assertFalse(result.inventoryChanged());
        assertEquals(new ItemStack("minecraft:raw_gold", 1, 64),
                furnace.getSlot(FurnaceService.INPUT_SLOT).orElseThrow());
        assertEquals(new ItemStack("minecraft:blaze_rod", 1, 64),
                furnace.getSlot(FurnaceService.FUEL_SLOT).orElseThrow());
    }

    @Test
    void accumulatesRecipeExperienceUntilOutputIsCollected() {
        FurnaceService service = new FurnaceService();
        ContainerInventory furnace = new ContainerInventory(3);
        furnace.setSlot(0, new ItemStack("minecraft:raw_iron", 2, 64));
        furnace.setSlot(1, new ItemStack("minecraft:coal", 1, 64));

        service.tick(31, 64, 0, furnace, FurnaceService.Kind.BLAST_FURNACE, 200);
        assertEquals(1400, service.snapshotState(31, 64, 0).pendingExperienceMilli());
        assertEquals(700, service.collectExperience(31, 64, 0, 1, 2));
        assertEquals(700, service.snapshotState(31, 64, 0).pendingExperienceMilli());
        assertEquals(700, service.collectExperience(31, 64, 0, 1, 1));
        assertEquals(0, service.snapshotState(31, 64, 0).pendingExperienceMilli());
    }

    @Test
    void supportsWoodAndCoalBlockAsFuel() {
        FurnaceService service = new FurnaceService();
        String[] fuels = {"minecraft:oak_log", "minecraft:oak_planks", "minecraft:coal_block"};
        int[] durations = {300, 300, 16000};

        for (int i = 0; i < fuels.length; i++) {
            ContainerInventory furnace = new ContainerInventory(3);
            furnace.setSlot(FurnaceService.INPUT_SLOT, new ItemStack("minecraft:raw_iron", 1, 64));
            furnace.setSlot(FurnaceService.FUEL_SLOT, new ItemStack(fuels[i], 1, 64));
            FurnaceService.TickResult result = service.tick(i, 64, 20, furnace, 1);
            assertEquals(durations[i] - 1, result.burnTicksRemaining(), fuels[i]);
            assertTrue(furnace.getSlot(FurnaceService.FUEL_SLOT).isEmpty(), fuels[i]);
        }
    }

    @Test
    void blastFurnaceSmeltsMetalsTwiceAsFastAndRejectsFood() {
        FurnaceService service = new FurnaceService();
        ContainerInventory furnace = new ContainerInventory(3);
        furnace.setSlot(FurnaceService.INPUT_SLOT, new ItemStack("minecraft:raw_iron", 1, 64));
        furnace.setSlot(FurnaceService.FUEL_SLOT, new ItemStack("minecraft:coal", 1, 64));

        FurnaceService.TickResult result = service.tick(
                10, 64, 10, furnace, FurnaceService.Kind.BLAST_FURNACE, 100);

        assertEquals(0, result.cookProgress());
        assertEquals(new ItemStack("minecraft:iron_ingot", 1, 64),
                furnace.getSlot(FurnaceService.OUTPUT_SLOT).orElseThrow());

        ContainerInventory food = new ContainerInventory(3);
        food.setSlot(FurnaceService.INPUT_SLOT, new ItemStack("minecraft:beef", 1, 64));
        food.setSlot(FurnaceService.FUEL_SLOT, new ItemStack("minecraft:coal", 1, 64));
        FurnaceService.TickResult rejected = service.tick(
                11, 64, 10, food, FurnaceService.Kind.BLAST_FURNACE, 100);
        assertEquals(0, rejected.burnTicksRemaining());
        assertTrue(food.getSlot(FurnaceService.FUEL_SLOT).isPresent());
        assertTrue(food.getSlot(FurnaceService.INPUT_SLOT).isPresent());
    }

    @Test
    void smokerCooksFoodTwiceAsFastAndRejectsMetals() {
        FurnaceService service = new FurnaceService();
        ContainerInventory smoker = new ContainerInventory(3);
        smoker.setSlot(FurnaceService.INPUT_SLOT, new ItemStack("minecraft:beef", 1, 64));
        smoker.setSlot(FurnaceService.FUEL_SLOT, new ItemStack("minecraft:coal", 1, 64));

        FurnaceService.TickResult result = service.tick(
                12, 64, 10, smoker, FurnaceService.Kind.SMOKER, 100);

        assertEquals(new ItemStack("minecraft:cooked_beef", 1, 64),
                smoker.getSlot(FurnaceService.OUTPUT_SLOT).orElseThrow());
        assertEquals(0, result.cookProgress());

        ContainerInventory metal = new ContainerInventory(3);
        metal.setSlot(FurnaceService.INPUT_SLOT, new ItemStack("minecraft:raw_gold", 1, 64));
        metal.setSlot(FurnaceService.FUEL_SLOT, new ItemStack("minecraft:coal", 1, 64));
        FurnaceService.TickResult rejected = service.tick(
                13, 64, 10, metal, FurnaceService.Kind.SMOKER, 100);
        assertEquals(0, rejected.burnTicksRemaining());
        assertTrue(metal.getSlot(FurnaceService.FUEL_SLOT).isPresent());
        assertTrue(metal.getSlot(FurnaceService.INPUT_SLOT).isPresent());
    }

    @Test
    void smokerSupportsRabbitAndMuttonRecipes() {
        FurnaceService service = new FurnaceService();
        String[] inputs = {"minecraft:rabbit", "minecraft:mutton"};
        String[] outputs = {"minecraft:cooked_rabbit", "minecraft:cooked_mutton"};

        for (int i = 0; i < inputs.length; i++) {
            ContainerInventory smoker = new ContainerInventory(3);
            smoker.setSlot(FurnaceService.INPUT_SLOT, new ItemStack(inputs[i], 1, 64));
            smoker.setSlot(FurnaceService.FUEL_SLOT, new ItemStack("minecraft:coal", 1, 64));
            service.tick(i + 20, 64, 20, smoker, FurnaceService.Kind.SMOKER, 100);
            assertEquals(new ItemStack(outputs[i], 1, 64),
                    smoker.getSlot(FurnaceService.OUTPUT_SLOT).orElseThrow());
        }
    }

    @Test
    void furnaceTickWaitsForContainerTransactionMonitorAndRunsAsOneInventoryOperation() throws Exception {
        FurnaceService service = new FurnaceService();
        ContainerInventory furnace = new ContainerInventory(3);
        furnace.setSlot(FurnaceService.INPUT_SLOT, new ItemStack("minecraft:raw_iron", 1, 64));
        furnace.setSlot(FurnaceService.FUEL_SLOT, new ItemStack("minecraft:coal", 1, 64));
        CountDownLatch started = new CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Thread ticker = new Thread(() -> {
            started.countDown();
            try {
                service.tick(40, 64, 40, furnace, 200);
            } catch (Throwable throwable) {
                failure.set(throwable);
            }
        }, "furnace-atomic-tick-test");

        synchronized (furnace) {
            ticker.start();
            assertTrue(started.await(2, TimeUnit.SECONDS));
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
            while (ticker.getState() != Thread.State.BLOCKED && System.nanoTime() < deadline) {
                Thread.onSpinWait();
            }
            assertEquals(Thread.State.BLOCKED, ticker.getState(),
                    "tick must wait for the same inventory monitor used by container transactions");
            assertEquals(new ItemStack("minecraft:raw_iron", 1, 64),
                    furnace.getSlot(FurnaceService.INPUT_SLOT).orElseThrow());
            assertEquals(new ItemStack("minecraft:coal", 1, 64),
                    furnace.getSlot(FurnaceService.FUEL_SLOT).orElseThrow());
            assertTrue(furnace.getSlot(FurnaceService.OUTPUT_SLOT).isEmpty());
        }

        ticker.join(TimeUnit.SECONDS.toMillis(2));
        assertFalse(ticker.isAlive(), "furnace tick did not finish");
        assertNull(failure.get());
        assertEquals(new ItemStack("minecraft:iron_ingot", 1, 64),
                furnace.getSlot(FurnaceService.OUTPUT_SLOT).orElseThrow());
        assertTrue(furnace.getSlot(FurnaceService.INPUT_SLOT).isEmpty());
    }

    @Test
    void rejectsUnsupportedFuelAndInvalidElapsedTicks() {
        FurnaceService service = new FurnaceService();
        ContainerInventory furnace = new ContainerInventory(3);
        furnace.setSlot(FurnaceService.INPUT_SLOT, new ItemStack("minecraft:raw_iron", 1, 64));
        furnace.setSlot(FurnaceService.FUEL_SLOT, new ItemStack("minecraft:iron_ingot", 1, 64));

        assertEquals(0, service.tick(0, 0, 0, furnace, 200).cookProgress());
        assertThrows(IllegalArgumentException.class, () -> service.tick(0, 0, 0, furnace, -1));
    }
 
    @Test
    void furnaceSmeltsCommonBuildingMaterialsAndProducesVanillaOutputs() {
        FurnaceService service = new FurnaceService();
        String[] inputs = {
                "minecraft:sand", "minecraft:cobblestone", "minecraft:stone",
                "minecraft:clay_ball", "minecraft:oak_log", "minecraft:cactus"
        };
        String[] outputs = {
                "minecraft:glass", "minecraft:stone", "minecraft:smooth_stone",
                "minecraft:brick", "minecraft:charcoal", "minecraft:green_dye"
        };
        int[] experienceMilli = {100, 100, 100, 300, 100, 200};

        for (int i = 0; i < inputs.length; i++) {
            ContainerInventory furnace = new ContainerInventory(3);
            furnace.setSlot(FurnaceService.INPUT_SLOT, new ItemStack(inputs[i], 1, 64));
            furnace.setSlot(FurnaceService.FUEL_SLOT, new ItemStack("minecraft:blaze_rod", 1, 64));
            service.tick(i + 100, 64, 0, furnace, FurnaceService.Kind.FURNACE, 200);
            assertEquals(new ItemStack(outputs[i], 1, 64),
                    furnace.getSlot(FurnaceService.OUTPUT_SLOT).orElseThrow(), inputs[i]);
            assertEquals(experienceMilli[i],
                    service.snapshotState(i + 100, 64, 0).pendingExperienceMilli(), inputs[i]);
        }
    }

    @Test
    void furnaceSmeltsNetherMaterialsAndAdditionalVanillaInputs() {
        FurnaceService service = new FurnaceService();
        String[] inputs = {
                "minecraft:red_sand", "minecraft:wet_sponge", "minecraft:netherrack",
                "minecraft:ancient_debris", "minecraft:clay", "minecraft:sea_pickle"
        };
        String[] outputs = {
                "minecraft:glass", "minecraft:sponge", "minecraft:nether_brick",
                "minecraft:netherite_scrap", "minecraft:hardened_clay", "minecraft:lime_dye"
        };
        int[] experienceMilli = {100, 150, 100, 2000, 100, 100};

        for (int i = 0; i < inputs.length; i++) {
            ContainerInventory furnace = new ContainerInventory(3);
            furnace.setSlot(FurnaceService.INPUT_SLOT, new ItemStack(inputs[i], 1, 64));
            furnace.setSlot(FurnaceService.FUEL_SLOT, new ItemStack("minecraft:blaze_rod", 1, 64));
            service.tick(i + 300, 64, 0, furnace, FurnaceService.Kind.FURNACE, 200);
            assertEquals(new ItemStack(outputs[i], 1, 64),
                    furnace.getSlot(FurnaceService.OUTPUT_SLOT).orElseThrow(), inputs[i]);
            assertEquals(experienceMilli[i],
                    service.snapshotState(i + 300, 64, 0).pendingExperienceMilli(), inputs[i]);
        }
    }

    @Test
    void smeltsAllVanillaOreVariantsInBlastFurnace() {
        FurnaceService service = new FurnaceService();
        String[] inputs = {"minecraft:iron_ore", "minecraft:deepslate_iron_ore",
                "minecraft:gold_ore", "minecraft:deepslate_gold_ore",
                "minecraft:copper_ore", "minecraft:deepslate_copper_ore"};
        String[] outputs = {"minecraft:iron_ingot", "minecraft:iron_ingot",
                "minecraft:gold_ingot", "minecraft:gold_ingot",
                "minecraft:copper_ingot", "minecraft:copper_ingot"};
        int[] experience = {700, 700, 1000, 1000, 700, 700};
        for (int i = 0; i < inputs.length; i++) {
            ContainerInventory furnace = new ContainerInventory(3);
            furnace.setSlot(0, new ItemStack(inputs[i], 1, 64));
            furnace.setSlot(1, new ItemStack("minecraft:coal", 1, 64));
            service.tick(i + 500, 64, 0, furnace, FurnaceService.Kind.BLAST_FURNACE, 100);
            assertEquals(new ItemStack(outputs[i], 1, 64), furnace.getSlot(2).orElseThrow(), inputs[i]);
            assertEquals(experience[i], service.snapshotState(i + 500, 64, 0).pendingExperienceMilli(), inputs[i]);
        }
    }

    @Test
    void smokerSupportsPorkchopKelpAndChorusFruit() {
        FurnaceService service = new FurnaceService();
        String[] inputs = {"minecraft:porkchop", "minecraft:kelp", "minecraft:chorus_fruit"};
        String[] outputs = {"minecraft:cooked_porkchop", "minecraft:dried_kelp", "minecraft:popped_chorus_fruit"};
        int[] experience = {350, 100, 100};
        for (int i = 0; i < inputs.length; i++) {
            ContainerInventory smoker = new ContainerInventory(3);
            smoker.setSlot(0, new ItemStack(inputs[i], 1, 64));
            smoker.setSlot(1, new ItemStack("minecraft:coal", 1, 64));
            service.tick(i + 600, 64, 0, smoker, FurnaceService.Kind.SMOKER, 100);
            assertEquals(new ItemStack(outputs[i], 1, 64), smoker.getSlot(2).orElseThrow(), inputs[i]);
            assertEquals(experience[i], service.snapshotState(i + 600, 64, 0).pendingExperienceMilli(), inputs[i]);
        }
    }

    @Test
    void supportsAllWoodFamiliesBambooAndDriedKelpAsFuel() {
        FurnaceService service = new FurnaceService();
        String[] fuels = {"minecraft:spruce_planks", "minecraft:birch_planks",
                "minecraft:jungle_planks", "minecraft:acacia_planks", "minecraft:dark_oak_planks",
                "minecraft:mangrove_planks", "minecraft:cherry_planks", "minecraft:pale_oak_planks",
                "minecraft:crimson_planks", "minecraft:warped_planks", "minecraft:bamboo",
                "minecraft:bamboo_block", "minecraft:dried_kelp_block"};
        int[] durations = {300, 300, 300, 300, 300, 300, 300, 300, 300, 300, 50, 300, 4000};
        for (int i = 0; i < fuels.length; i++) {
            ContainerInventory furnace = new ContainerInventory(3);
            furnace.setSlot(0, new ItemStack("minecraft:raw_iron", 1, 64));
            furnace.setSlot(1, new ItemStack(fuels[i], 1, 64));
            FurnaceService.TickResult result = service.tick(i + 800, 64, 0, furnace, 1);
            assertEquals(durations[i] - 1, result.burnTicksRemaining(), fuels[i]);
            assertTrue(furnace.getSlot(1).isEmpty(), fuels[i]);
        }
    }

    @Test
    void specializedFurnacesRejectGeneralRecipesWithoutConsumingFuel() {
        FurnaceService service = new FurnaceService();
        for (FurnaceService.Kind kind : new FurnaceService.Kind[] {
                FurnaceService.Kind.BLAST_FURNACE, FurnaceService.Kind.SMOKER
        }) {
            ContainerInventory inventory = new ContainerInventory(3);
            inventory.setSlot(0, new ItemStack("minecraft:sand", 1, 64));
            inventory.setSlot(1, new ItemStack("minecraft:coal", 1, 64));
            FurnaceService.TickResult result = service.tick(kind.ordinal() + 900, 64, 0,
                    inventory, kind, 200);
            assertEquals(0, result.burnTicksRemaining(), kind.name());
            assertTrue(inventory.getSlot(0).isPresent(), kind.name());
            assertTrue(inventory.getSlot(1).isPresent(), kind.name());
            assertTrue(inventory.getSlot(2).isEmpty(), kind.name());
        }
    }

    @Test
    void charcoalIsAValidFuelWithCoalEquivalentBurnDuration() {
        FurnaceService service = new FurnaceService();
        ContainerInventory furnace = new ContainerInventory(3);
        furnace.setSlot(FurnaceService.INPUT_SLOT, new ItemStack("minecraft:raw_iron", 1, 64));
        furnace.setSlot(FurnaceService.FUEL_SLOT, new ItemStack("minecraft:charcoal", 1, 64));

        FurnaceService.TickResult result = service.tick(200, 64, 0, furnace, 1);
        assertEquals(1599, result.burnTicksRemaining());
        assertTrue(furnace.getSlot(FurnaceService.FUEL_SLOT).isEmpty());
    }
}
