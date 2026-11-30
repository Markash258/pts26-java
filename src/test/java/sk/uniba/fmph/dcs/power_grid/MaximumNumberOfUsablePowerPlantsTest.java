package sk.uniba.fmph.dcs.power_grid;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class MaximumNumberOfUsablePowerPlantsTest {

    private final MaximumNumberOfUsablePowerPlants maxUsable = new MaximumNumberOfUsablePowerPlants();

    @Test
    public void returnsZeroWhenNoPlantsOwned() {
        assertEquals(0, maxUsable.numberOfSuppliableTowns(List.of(Resource.COAL, Resource.OIL), List.of()));
    }

    @Test
    public void returnsZeroWhenNotEnoughFuelForAnyPlant() {
        PowerPlant coalPlant = new PowerPlant(new PowerPlantNumber(4), List.of(Resource.COAL), 2, 1);

        assertEquals(0, maxUsable.numberOfSuppliableTowns(List.of(Resource.COAL), List.of(coalPlant)));
    }

    @Test
    public void ecoPlantSuppliesCitiesWithNoFuel() {
        PowerPlant ecoPlant = new PowerPlant(new PowerPlantNumber(13), List.of(), 0, 2);

        assertEquals(2, maxUsable.numberOfSuppliableTowns(List.of(), List.of(ecoPlant)));
    }

    @Test
    public void ignoresUnusedExtraResources() {
        PowerPlant oilPlant = new PowerPlant(new PowerPlantNumber(3), List.of(Resource.OIL), 2, 1);

        int cities = maxUsable.numberOfSuppliableTowns(
                List.of(Resource.OIL, Resource.OIL, Resource.OIL, Resource.COAL, Resource.URANIUM),
                List.of(oilPlant));

        assertEquals(1, cities);
    }

    @Test
    public void choosesHigherCapacityPlantWhenFuelIsLimited() {
        PowerPlant weakCoal = new PowerPlant(new PowerPlantNumber(4), List.of(Resource.COAL), 2, 1);
        PowerPlant strongCoal = new PowerPlant(new PowerPlantNumber(15), List.of(Resource.COAL), 2, 3);

        int cities = maxUsable.numberOfSuppliableTowns(
                List.of(Resource.COAL, Resource.COAL),
                List.of(weakCoal, strongCoal));

        assertEquals(3, cities);
    }

    @Test
    public void optimizesFuelAcrossHybridAndSingleFuelPlants() {
        PowerPlant hybrid = new PowerPlant(new PowerPlantNumber(21), List.of(Resource.COAL, Resource.OIL), 2, 4);
        PowerPlant coalOnly = new PowerPlant(new PowerPlantNumber(15), List.of(Resource.COAL), 2, 3);
        PowerPlant oilOnly = new PowerPlant(new PowerPlantNumber(16), List.of(Resource.OIL), 2, 3);

        int cities = maxUsable.numberOfSuppliableTowns(
                List.of(Resource.COAL, Resource.COAL, Resource.OIL, Resource.OIL),
                List.of(hybrid, coalOnly, oilOnly));

        assertEquals(7, cities);
    }

    @Test
    public void powersAllPlantsWhenEnoughFuelExists() {
        PowerPlant coalPlant = new PowerPlant(new PowerPlantNumber(10), List.of(Resource.COAL), 2, 2);
        PowerPlant garbagePlant = new PowerPlant(new PowerPlantNumber(14), List.of(Resource.GARBAGE), 2, 2);
        PowerPlant nuclearPlant = new PowerPlant(new PowerPlantNumber(11), List.of(Resource.URANIUM), 1, 2);

        int cities = maxUsable.numberOfSuppliableTowns(
                List.of(Resource.COAL, Resource.COAL, Resource.GARBAGE, Resource.GARBAGE, Resource.URANIUM),
                List.of(coalPlant, garbagePlant, nuclearPlant));

        assertEquals(6, cities);
    }

    @Test
    public void rejectsNullArgumentsAndNullElements() {
        PowerPlant coalPlant = new PowerPlant(new PowerPlantNumber(4), List.of(Resource.COAL), 1, 1);

        assertThrows(NullPointerException.class,
                () -> maxUsable.numberOfSuppliableTowns(null, List.of(coalPlant)));
        assertThrows(NullPointerException.class,
                () -> maxUsable.numberOfSuppliableTowns(List.of(Resource.COAL), null));
        assertThrows(NullPointerException.class,
                () -> maxUsable.numberOfSuppliableTowns(Arrays.asList((Resource) null), List.of(coalPlant)));
        assertThrows(NullPointerException.class,
                () -> maxUsable.numberOfSuppliableTowns(List.of(), Arrays.asList((PowerPlant) null)));
    }
}
