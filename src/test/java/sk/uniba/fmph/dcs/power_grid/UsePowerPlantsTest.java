package sk.uniba.fmph.dcs.power_grid;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class UsePowerPlantsTest {

    private final UsePowerPlants usePowerPlants = new UsePowerPlants();

    @Test
    public void emptyPlantsAndEmptyResourcesSuppliesZeroCities() {
        Result<Integer> result = usePowerPlants.numberOfSuppliableTowns(List.of(), List.of());

        assertTrue(result.isSuccess());
        assertEquals(Integer.valueOf(0), result.getValue());
    }

    @Test
    public void singleCoalPlantWithExactFuelSucceeds() {
        PowerPlant coalPlant = new PowerPlant(new PowerPlantNumber(4), List.of(Resource.COAL), 2, 1);

        Result<Integer> result = usePowerPlants.numberOfSuppliableTowns(
                List.of(Resource.COAL, Resource.COAL), List.of(coalPlant));

        assertTrue(result.isSuccess());
        assertEquals(Integer.valueOf(1), result.getValue());
    }

    @Test
    public void ecoPlantNeedsNoFuel() {
        PowerPlant ecoPlant = new PowerPlant(new PowerPlantNumber(13), List.of(), 0, 1);

        Result<Integer> result = usePowerPlants.numberOfSuppliableTowns(List.of(), List.of(ecoPlant));

        assertTrue(result.isSuccess());
        assertEquals(Integer.valueOf(1), result.getValue());
    }

    @Test
    public void hybridPlantAcceptsMixedCoalAndOil() {
        PowerPlant hybrid = new PowerPlant(new PowerPlantNumber(5), List.of(Resource.COAL, Resource.OIL), 2, 1);

        Result<Integer> result = usePowerPlants.numberOfSuppliableTowns(
                List.of(Resource.COAL, Resource.OIL), List.of(hybrid));

        assertTrue(result.isSuccess());
        assertEquals(Integer.valueOf(1), result.getValue());
    }

    @Test
    public void hybridAndSingleFuelPlantAssignWithoutStarving() {
        PowerPlant hybrid = new PowerPlant(new PowerPlantNumber(12), List.of(Resource.COAL, Resource.OIL), 2, 2);
        PowerPlant coalOnly = new PowerPlant(new PowerPlantNumber(8), List.of(Resource.COAL), 3, 2);

        Result<Integer> result = usePowerPlants.numberOfSuppliableTowns(
                List.of(Resource.COAL, Resource.COAL, Resource.COAL, Resource.OIL, Resource.OIL),
                List.of(hybrid, coalOnly));

        assertTrue(result.isSuccess());
        assertEquals(Integer.valueOf(4), result.getValue());
    }

    @Test
    public void failsWhenTooFewResourcesProvided() {
        PowerPlant coalPlant = new PowerPlant(new PowerPlantNumber(4), List.of(Resource.COAL), 2, 1);

        Result<Integer> result = usePowerPlants.numberOfSuppliableTowns(
                List.of(Resource.COAL), List.of(coalPlant));

        assertTrue(result.isFailure());
    }

    @Test
    public void failsWhenExtraResourcesProvided() {
        PowerPlant coalPlant = new PowerPlant(new PowerPlantNumber(4), List.of(Resource.COAL), 2, 1);

        Result<Integer> result = usePowerPlants.numberOfSuppliableTowns(
                List.of(Resource.COAL, Resource.COAL, Resource.COAL), List.of(coalPlant));

        assertTrue(result.isFailure());
    }

    @Test
    public void failsWhenWrongResourceTypeProvided() {
        PowerPlant coalPlant = new PowerPlant(new PowerPlantNumber(4), List.of(Resource.COAL), 2, 1);

        Result<Integer> result = usePowerPlants.numberOfSuppliableTowns(
                List.of(Resource.OIL, Resource.OIL), List.of(coalPlant));

        assertTrue(result.isFailure());
    }

    @Test
    public void rejectsNullArgumentsAndNullElements() {
        PowerPlant coalPlant = new PowerPlant(new PowerPlantNumber(4), List.of(Resource.COAL), 1, 1);

        assertThrows(NullPointerException.class,
                () -> usePowerPlants.numberOfSuppliableTowns(null, List.of(coalPlant)));
        assertThrows(NullPointerException.class,
                () -> usePowerPlants.numberOfSuppliableTowns(List.of(Resource.COAL), null));
        assertThrows(NullPointerException.class,
                () -> usePowerPlants.numberOfSuppliableTowns(Arrays.asList((Resource) null), List.of(coalPlant)));
        assertThrows(NullPointerException.class,
                () -> usePowerPlants.numberOfSuppliableTowns(List.of(), Arrays.asList((PowerPlant) null)));
    }
}
