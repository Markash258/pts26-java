package sk.uniba.fmph.dcs.power_grid;

import java.util.List;
import java.util.Optional;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class PlayerPowerPlantsTest {

    private static final PowerPlant COAL_4 =
            new PowerPlant(new PowerPlantNumber(4), List.of(Resource.COAL), 2, 1);
    private static final PowerPlant OIL_3 =
            new PowerPlant(new PowerPlantNumber(3), List.of(Resource.OIL), 2, 1);
    private static final PowerPlant HYBRID_5 =
            new PowerPlant(new PowerPlantNumber(5), List.of(Resource.COAL, Resource.OIL), 2, 1);
    private static final PowerPlant COAL_10 =
            new PowerPlant(new PowerPlantNumber(10), List.of(Resource.COAL), 2, 2);

    @Test
    public void bestPowerPlantReturnsEmptyWhenNoPlantsOwned() {
        PlayerPowerPlants plants = new PlayerPowerPlants();

        assertTrue(plants.bestPowerPlant().isEmpty());
        assertTrue(plants.getPowerPlants().isEmpty());
    }

    @Test
    public void bestPowerPlantReturnsHighestCardNumber() {
        PlayerPowerPlants plants = new PlayerPowerPlants(List.of(OIL_3, COAL_10, COAL_4));

        assertEquals(Optional.of(new PowerPlantNumber(10)), plants.bestPowerPlant());
    }

    @Test
    public void getPowerPlantsReturnsUnmodifiableCopy() {
        PlayerPowerPlants plants = new PlayerPowerPlants(List.of(COAL_4));
        List<PowerPlant> snapshot = plants.getPowerPlants();

        assertEquals(List.of(COAL_4), snapshot);
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add(OIL_3));
    }

    @Test
    public void receivePowerPlantReturnsTrueUpToThreeAndFalseAboveLimit() {
        PlayerPowerPlants plants = new PlayerPowerPlants();

        assertTrue(plants.receivePowerPlant(OIL_3));
        assertTrue(plants.receivePowerPlant(COAL_4));
        assertTrue(plants.receivePowerPlant(HYBRID_5));
        assertFalse(plants.receivePowerPlant(COAL_10));
        assertEquals(4, plants.getPowerPlants().size());
        assertEquals(Optional.of(new PowerPlantNumber(10)), plants.bestPowerPlant());
    }

    @Test
    public void receivePowerPlantRejectsNullAndDuplicateNumber() {
        PlayerPowerPlants plants = new PlayerPowerPlants(List.of(COAL_4));
        PowerPlant duplicateNumber = new PowerPlant(new PowerPlantNumber(4), List.of(Resource.OIL), 1, 2);

        assertThrows(NullPointerException.class, () -> plants.receivePowerPlant(null));
        assertThrows(IllegalArgumentException.class, () -> plants.receivePowerPlant(duplicateNumber));
        assertEquals(List.of(COAL_4), plants.getPowerPlants());
    }

    @Test
    public void removePowerPlantSucceedsWhenRemainingResourcesFit() {
        PlayerPowerPlants plants = new PlayerPowerPlants(List.of(COAL_4, COAL_10));

        Optional<RequestError> error = plants.removePowerPlant(
                new PowerPlantNumber(4), List.of(Resource.COAL, Resource.COAL));

        assertTrue(error.isEmpty());
        assertEquals(List.of(COAL_10), plants.getPowerPlants());
    }

    @Test
    public void removePowerPlantRejectsNotOwnedPlant() {
        PlayerPowerPlants plants = new PlayerPowerPlants(List.of(COAL_4));

        Optional<RequestError> error = plants.removePowerPlant(new PowerPlantNumber(99), List.of());

        assertTrue(error.isPresent());
        assertEquals(List.of(COAL_4), plants.getPowerPlants());
    }

    @Test
    public void removePowerPlantRejectsWhenRemainingResourcesCannotBeStored() {
        PlayerPowerPlants plants = new PlayerPowerPlants(List.of(COAL_4, OIL_3));

        Optional<RequestError> error = plants.removePowerPlant(
                new PowerPlantNumber(4), List.of(Resource.COAL));

        assertTrue(error.isPresent());
        assertEquals(List.of(COAL_4, OIL_3), plants.getPowerPlants());
    }

    @Test
    public void removePowerPlantRejectsNullArguments() {
        PlayerPowerPlants plants = new PlayerPowerPlants(List.of(COAL_4));

        assertThrows(NullPointerException.class, () -> plants.removePowerPlant(null, List.of()));
        assertThrows(NullPointerException.class,
                () -> plants.removePowerPlant(new PowerPlantNumber(4), null));
    }

    @Test
    public void canStoreResourcesChecksStorageCapacity() {
        PlayerPowerPlants plants = new PlayerPowerPlants(List.of(COAL_4));

        assertTrue(plants.canStoreResources(List.of(Resource.COAL, Resource.COAL, Resource.COAL, Resource.COAL)));
        assertFalse(plants.canStoreResources(
                List.of(Resource.COAL, Resource.COAL, Resource.COAL, Resource.COAL, Resource.COAL)));
        assertFalse(plants.canStoreResources(List.of(Resource.OIL)));
        assertThrows(NullPointerException.class, () -> plants.canStoreResources(null));
    }

    @Test
    public void numberOfConnectableCitiesReturnsMaxSuppliableCities() {
        PlayerPowerPlants plants = new PlayerPowerPlants(List.of(COAL_4, COAL_10));

        assertEquals(2, plants.numberOfConnectableCities(List.of(Resource.COAL, Resource.COAL)));
        assertEquals(3, plants.numberOfConnectableCities(
                List.of(Resource.COAL, Resource.COAL, Resource.COAL, Resource.COAL)));
        assertThrows(NullPointerException.class, () -> plants.numberOfConnectableCities(null));
    }

    @Test
    public void usePowerPlantSucceedsForOwnedPlantsWithMatchingFuel() {
        PlayerPowerPlants plants = new PlayerPowerPlants(List.of(COAL_4, COAL_10));

        Result<Integer> result = plants.usePowerPlant(
                List.of(new PowerPlantNumber(10)), List.of(Resource.COAL, Resource.COAL));

        assertTrue(result.isSuccess());
        assertEquals(Integer.valueOf(2), result.getValue());
    }

    @Test
    public void usePowerPlantRejectsNotOwnedOrDuplicatePlants() {
        PlayerPowerPlants plants = new PlayerPowerPlants(List.of(COAL_4));

        Result<Integer> notOwned = plants.usePowerPlant(
                List.of(new PowerPlantNumber(10)), List.of(Resource.COAL, Resource.COAL));
        Result<Integer> duplicate = plants.usePowerPlant(
                List.of(new PowerPlantNumber(4), new PowerPlantNumber(4)),
                List.of(Resource.COAL, Resource.COAL, Resource.COAL, Resource.COAL));

        assertTrue(notOwned.isFailure());
        assertTrue(duplicate.isFailure());
        assertThrows(NullPointerException.class, () -> plants.usePowerPlant(null, List.of()));
        assertThrows(NullPointerException.class, () -> plants.usePowerPlant(List.of(), null));
    }
}
