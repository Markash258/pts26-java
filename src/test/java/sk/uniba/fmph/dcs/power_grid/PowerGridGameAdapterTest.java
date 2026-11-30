package sk.uniba.fmph.dcs.power_grid;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class PowerGridGameAdapterTest {

    private static final Map<Integer, PlayerColor> PLAYERS = Map.of(
            0, PlayerColor.RED,
            1, PlayerColor.YELLOW,
            2, PlayerColor.BLUE,
            3, PlayerColor.GREEN);

    @Test
    public void convertsAndDelegatesAuctionCalls() {
        final FakeGameController controller = new FakeGameController("{\"phase\":\"AUCTION\"}");
        final PowerGridGameAdapter adapter = new PowerGridGameAdapter(controller, PLAYERS);

        final Result<SerializedGameState> selectResult = adapter.selectPowerPlantToBid(0, 7, 10);
        assertTrue(selectResult.isSuccess());
        assertEquals(new SerializedGameState("{\"phase\":\"AUCTION\"}"), selectResult.getValue());
        assertEquals("selectPowerPlantToBid", controller.lastMethod);
        assertEquals(PlayerColor.RED, controller.lastPlayer);
        assertEquals(new PowerPlantNumber(7), controller.lastPlantNumber);
        assertEquals(10, controller.lastAmount);

        assertTrue(adapter.doNotWantPowerPlant(1).isSuccess());
        assertEquals("doNotWantPowerPlant", controller.lastMethod);
        assertEquals(PlayerColor.YELLOW, controller.lastPlayer);

        assertTrue(adapter.bidForCurrentPowerPlant(2, 15).isSuccess());
        assertEquals("bidForCurrentPowerPlant", controller.lastMethod);
        assertEquals(PlayerColor.BLUE, controller.lastPlayer);
        assertEquals(15, controller.lastAmount);

        assertTrue(adapter.doNotBidForCurrentPowerPlant(3).isSuccess());
        assertEquals("doNotBidForCurrentPowerPlant", controller.lastMethod);
        assertEquals(PlayerColor.GREEN, controller.lastPlayer);
    }

    @Test
    public void convertsResourcesPlantsAndTownsForRemainingCalls() {
        final FakeGameController controller = new FakeGameController("{\"ok\":true}");
        final PowerGridGameAdapter adapter = new PowerGridGameAdapter(
                controller, Map.of(10, PlayerColor.PURPLE));

        assertTrue(adapter.removePowerPlant(10, 4, "CO").isSuccess());
        assertEquals("removePowerPlant", controller.lastMethod);
        assertEquals(PlayerColor.PURPLE, controller.lastPlayer);
        assertEquals(new PowerPlantNumber(4), controller.lastPlantNumber);
        assertEquals(List.of(Resource.COAL, Resource.OIL), controller.lastResources);

        assertTrue(adapter.buyResources(10, "CGU").isSuccess());
        assertEquals("buyResources", controller.lastMethod);
        assertEquals(List.of(Resource.COAL, Resource.GARBAGE, Resource.URANIUM), controller.lastResources);

        assertTrue(adapter.buyHouses(10, List.of("Berlin", "Hamburg")).isSuccess());
        assertEquals("buyHouses", controller.lastMethod);
        assertEquals(List.of("Berlin", "Hamburg"), controller.lastTownNames);

        assertTrue(adapter.usePowerPlants(10, List.of(3, 12), "cOo").isSuccess());
        assertEquals("usePowerPlants", controller.lastMethod);
        assertEquals(List.of(new PowerPlantNumber(3), new PowerPlantNumber(12)), controller.lastPlantNumbers);
        assertEquals(List.of(Resource.COAL, Resource.OIL, Resource.OIL), controller.lastResources);
    }

    @Test
    public void allowsEmptyResourcesAndEmptyTownList() {
        final FakeGameController controller = new FakeGameController("{\"pass\":true}");
        final PowerGridGameAdapter adapter = new PowerGridGameAdapter(controller, PLAYERS);

        assertTrue(adapter.buyResources(0, "").isSuccess());
        assertEquals(List.of(), controller.lastResources);

        assertTrue(adapter.buyHouses(0, List.of()).isSuccess());
        assertEquals(List.of(), controller.lastTownNames);
    }

    @Test
    public void forwardsControllerErrorWithoutReadingState() {
        final FakeGameController controller = new FakeGameController("{\"unused\":true}");
        final RequestError expectedError = new RequestError("Not your turn.");
        controller.nextError = Optional.of(expectedError);
        final PowerGridGameAdapter adapter = new PowerGridGameAdapter(controller, PLAYERS);

        final Result<SerializedGameState> result = adapter.doNotWantPowerPlant(0);

        assertTrue(result.isFailure());
        assertEquals(expectedError, result.getError());
        assertFalse(controller.stateRead);
    }

    @Test
    public void rejectsInvalidExternalInputsBeforeCallingController() {
        final FakeGameController controller = new FakeGameController("{}");
        final PowerGridGameAdapter adapter = new PowerGridGameAdapter(controller, PLAYERS);

        assertTrue(adapter.doNotWantPowerPlant(99).isFailure());
        assertTrue(adapter.selectPowerPlantToBid(0, 0, 5).isFailure());
        assertTrue(adapter.buyResources(0, "CX").isFailure());
        assertTrue(adapter.buyResources(0, null).isFailure());
        assertTrue(adapter.buyHouses(0, null).isFailure());
        assertTrue(adapter.buyHouses(0, Arrays.asList("Berlin", null)).isFailure());
        assertTrue(adapter.usePowerPlants(0, null, "").isFailure());
        assertTrue(adapter.usePowerPlants(0, Arrays.asList(3, null), "").isFailure());
        assertTrue(adapter.usePowerPlants(0, List.of(-2), "").isFailure());

        assertEquals(0, controller.callCount);
    }

    @Test
    public void constructorRejectsDuplicateColors() {
        final FakeGameController controller = new FakeGameController("{}");
        assertThrows(IllegalArgumentException.class, () -> new PowerGridGameAdapter(
                controller, Map.of(0, PlayerColor.RED, 1, PlayerColor.RED)));
    }
}
