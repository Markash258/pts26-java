package sk.uniba.fmph.dcs.power_grid;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static sk.uniba.fmph.dcs.power_grid.Resource.COAL;
import static sk.uniba.fmph.dcs.power_grid.Resource.GARBAGE;
import static sk.uniba.fmph.dcs.power_grid.Resource.OIL;
import static sk.uniba.fmph.dcs.power_grid.Resource.URANIUM;

public class PlayerResourcesTest {

    private static final PowerPlant COAL_PLANT = new PowerPlant(new PowerPlantNumber(4), List.of(COAL), 2, 1);
    private static final PowerPlant OIL_PLANT = new PowerPlant(new PowerPlantNumber(3), List.of(OIL), 2, 1);
    private static final PowerPlant HYBRID = new PowerPlant(new PowerPlantNumber(5), List.of(COAL, OIL), 2, 1);
    private static final Map<Resource, Integer> NO_REFILL = Map.of(COAL, 0, OIL, 0, GARBAGE, 0, URANIUM, 0);

    private final PlayerPowerPlants plants = new PlayerPowerPlants();
    private final ResourcePool pool = new ResourcePool(Map.of());
    private final ResourceMarket market = new ResourceMarket(pool, List.of(COAL, COAL, COAL, OIL, OIL, OIL),
            Map.of(1, NO_REFILL, 2, NO_REFILL, 3, NO_REFILL));
    private final PlayerResources inventory = new PlayerResources(plants, market, pool);

    @Test
    public void buysAtExactBudgetAndKeepsEarlierSnapshots() {
        plants.receivePowerPlant(HYBRID);
        assertTrue(inventory.getResources().isEmpty());
        assertEquals(Integer.valueOf(8), inventory.buyResources(List.of(COAL), 8).getValue());
        List<Resource> snapshot = inventory.getResources();
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add(OIL));

        assertEquals(Integer.valueOf(16), inventory.buyResources(List.of(OIL, OIL), 16).getValue());
        assertEquals(List.of(COAL), snapshot);
        assertEquals(List.of(COAL, OIL, OIL), inventory.getResources());
        JSONObject stock = new JSONObject(market.toString());
        assertEquals(2, stock.getInt("coal"));
        assertEquals(1, stock.getInt("oil"));
    }

    @Test
    public void rejectsPurchasesThatExceedBudgetStockOrRemainingCapacity() {
        plants.receivePowerPlant(HYBRID);
        assertTrue(inventory.buyResources(List.of(COAL, COAL), 16).isSuccess());
        String stockAndPool = market.toString();

        assertTrue(inventory.buyResources(List.of(OIL), 7).isFailure());
        assertTrue(inventory.buyResources(List.of(COAL, COAL), 16).isFailure());
        assertTrue(inventory.buyResources(List.of(OIL, OIL, OIL), 24).isFailure());

        assertEquals(List.of(COAL, COAL), inventory.getResources());
        assertEquals(stockAndPool, market.toString());
    }

    @Test
    public void burnsMixedFuelOnlyAfterValidatingOwnershipAndSelection() {
        plants.receivePowerPlant(HYBRID);
        List<PowerPlantNumber> selected = List.of(HYBRID.getNumber());
        List<Resource> fuel = List.of(COAL, OIL);
        assertTrue(inventory.buyResources(fuel, 16).isSuccess());
        assertEquals(1, inventory.numberOfConnectableCities());
        String stockAndPool = market.toString();

        assertTrue(inventory.usePowerPlant(selected, List.of(COAL, COAL)).isFailure());
        assertTrue(inventory.usePowerPlant(List.of(HYBRID.getNumber(), HYBRID.getNumber()), fuel).isFailure());
        assertTrue(inventory.usePowerPlant(selected, List.of(OIL)).isFailure());
        assertEquals(fuel, inventory.getResources());
        assertEquals(stockAndPool, market.toString());

        assertEquals(Integer.valueOf(1), inventory.usePowerPlant(selected, fuel).getValue());
        assertEquals(0, inventory.numberOfConnectableCities());
        assertTrue(inventory.getResources().isEmpty());
        JSONObject supply = new JSONObject(pool.getStateString());
        assertEquals(1, supply.getInt("coal"));
        assertEquals(1, supply.getInt("oil"));
    }

    @Test
    public void runsAnEcologicalPlantWithEmptyStorage() {
        PowerPlant eco = new PowerPlant(new PowerPlantNumber(13), List.of(), 0, 1);
        plants.receivePowerPlant(eco);
        assertEquals(1, inventory.numberOfConnectableCities());
        assertEquals(Integer.valueOf(1), inventory.usePowerPlant(List.of(eco.getNumber()), List.of()).getValue());
        assertTrue(inventory.getResources().isEmpty());
    }

    @Test
    public void discardsOnlyWhenThePlayerOwnsTheFuelAndCanStoreTheRemainder() {
        plants.receivePowerPlant(COAL_PLANT);
        plants.receivePowerPlant(OIL_PLANT);
        List<Resource> fuel = List.of(COAL, OIL, OIL);
        assertTrue(inventory.buyResources(fuel, 24).isSuccess());
        String stockAndPool = market.toString();

        assertTrue(inventory.removePowerPlant(HYBRID.getNumber(), List.of(COAL)).isPresent());
        assertTrue(inventory.removePowerPlant(COAL_PLANT.getNumber(), List.of(COAL, COAL)).isPresent());
        assertTrue(inventory.removePowerPlant(COAL_PLANT.getNumber(), List.of()).isPresent());
        assertEquals(List.of(COAL_PLANT, OIL_PLANT), plants.getPowerPlants());
        assertEquals(fuel, inventory.getResources());
        assertEquals(stockAndPool, market.toString());

        assertTrue(inventory.removePowerPlant(COAL_PLANT.getNumber(), List.of(COAL)).isEmpty());
        assertEquals(List.of(OIL_PLANT), plants.getPowerPlants());
        assertEquals(List.of(OIL, OIL), inventory.getResources());
        JSONObject supply = new JSONObject(pool.getStateString());
        assertEquals(1, supply.getInt("coal"));
        assertEquals(0, supply.getInt("oil"));
    }

    @Test
    public void rejectsDiscardingOilFromAnEcologicalPlant() {
        PowerPlant eco = new PowerPlant(new PowerPlantNumber(13), List.of(), 0, 1);
        plants.receivePowerPlant(eco);
        plants.receivePowerPlant(OIL_PLANT);
        List<Resource> fuel = List.of(OIL);
        assertTrue(inventory.buyResources(fuel, 8).isSuccess());
        String poolBefore = pool.getStateString();

        assertTrue(inventory.removePowerPlant(eco.getNumber(), fuel).isPresent());
        assertEquals(List.of(eco, OIL_PLANT), plants.getPowerPlants());
        assertEquals(fuel, inventory.getResources());
        assertEquals(poolBefore, pool.getStateString());
    }

    @Test
    public void rejectsDiscardingMoreCoalThanTheScrappedPlantCanStore() {
        PowerPlant smallCoalPlant = new PowerPlant(new PowerPlantNumber(10), List.of(COAL), 1, 2);
        plants.receivePowerPlant(smallCoalPlant);
        plants.receivePowerPlant(HYBRID);
        List<Resource> fuel = List.of(COAL, COAL, COAL);
        assertTrue(inventory.buyResources(fuel, 24).isSuccess());
        String poolBefore = pool.getStateString();

        assertTrue(inventory.removePowerPlant(smallCoalPlant.getNumber(), fuel).isPresent());
        assertEquals(List.of(smallCoalPlant, HYBRID), plants.getPowerPlants());
        assertEquals(fuel, inventory.getResources());
        assertEquals(poolBefore, pool.getStateString());
    }

    @Test
    public void rejectsNullEntriesBeforeMovingFuelOrRemovingAPlant() {
        plants.receivePowerPlant(COAL_PLANT);
        assertTrue(inventory.buyResources(List.of(COAL), 8).isSuccess());
        String stockAndPool = market.toString();
        List<Resource> invalid = Arrays.asList(COAL, null);

        assertThrows(NullPointerException.class, () -> inventory.buyResources(invalid, 16));
        assertThrows(NullPointerException.class, () -> inventory.usePowerPlant(List.of(COAL_PLANT.getNumber()), invalid));
        assertThrows(NullPointerException.class, () -> inventory.removePowerPlant(COAL_PLANT.getNumber(), invalid));
        assertEquals(List.of(COAL_PLANT), plants.getPowerPlants());
        assertEquals(List.of(COAL), inventory.getResources());
        assertEquals(stockAndPool, market.toString());
    }
}
