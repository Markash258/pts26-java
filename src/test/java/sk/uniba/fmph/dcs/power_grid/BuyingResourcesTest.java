package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class BuyingResourcesTest {

    private static final List<PlayerColor> ORDER = List.of(PlayerColor.RED, PlayerColor.BLUE);
    private final TestBoard red = new TestBoard();
    private final TestBoard blue = new TestBoard();
    private final ResourceBuyingPhase phase = new BuyingResources(Map.of(PlayerColor.RED, red, PlayerColor.BLUE, blue));

    @Test
    public void forwardsEachPurchaseOnceInReversePlayerOrder() {
        phase.startPhase(ORDER);
        assertState("BLUE", "RED");
        assertTrue(phase.buyResources(PlayerColor.RED, List.of(Resource.OIL)).isFailure());
        assertTrue(red.requests.isEmpty());
        assertTrue(blue.requests.isEmpty());

        List<Resource> coal = List.of(Resource.COAL, Resource.COAL);
        assertEquals(PhaseStatus.PHASE_CONTINUES, phase.buyResources(PlayerColor.BLUE, coal).getValue());
        assertEquals(List.of(coal), blue.requests);
        assertState("RED");

        List<Resource> oil = List.of(Resource.OIL);
        assertEquals(PhaseStatus.PHASE_ENDS, phase.buyResources(PlayerColor.RED, oil).getValue());
        assertEquals(List.of(oil), red.requests);
        assertState();
    }

    @Test
    public void returnsTheBoardErrorAndLetsTheSamePlayerRetry() {
        phase.startPhase(ORDER);
        RequestError error = new RequestError("Insufficient storage.");
        blue.rejection = Optional.of(error);
        assertSame(error, phase.buyResources(PlayerColor.BLUE, List.of(Resource.COAL, Resource.COAL)).getError());
        assertState("BLUE", "RED");

        blue.rejection = Optional.empty();
        assertEquals(PhaseStatus.PHASE_CONTINUES,
                phase.buyResources(PlayerColor.BLUE, List.of(Resource.COAL)).getValue());
        assertEquals(List.of(List.of(Resource.COAL, Resource.COAL), List.of(Resource.COAL)), blue.requests);
        assertState("RED");
    }

    @Test
    public void passesWithoutCallingBoardsAndRestartsWithTheNextRoundOrder() {
        assertState();
        assertTrue(phase.buyResources(PlayerColor.BLUE, List.of()).isFailure());
        phase.startPhase(ORDER);
        assertEquals(PhaseStatus.PHASE_CONTINUES, phase.buyResources(PlayerColor.BLUE, List.of()).getValue());
        assertEquals(PhaseStatus.PHASE_ENDS, phase.buyResources(PlayerColor.RED, List.of()).getValue());
        assertState();
        assertTrue(phase.buyResources(PlayerColor.RED, List.of()).isFailure());
        assertTrue(red.requests.isEmpty());
        assertTrue(blue.requests.isEmpty());

        phase.startPhase(ORDER.reversed());
        assertState("RED", "BLUE");
    }

    @Test
    public void invalidResourcesLeaveTheTurnOpen() {
        phase.startPhase(ORDER);
        assertTrue(phase.buyResources(PlayerColor.BLUE, null).isFailure());
        assertTrue(phase.buyResources(PlayerColor.BLUE, Arrays.asList(Resource.OIL, null)).isFailure());
        assertTrue(blue.requests.isEmpty());
        assertState("BLUE", "RED");
    }

    @Test
    public void rejectsInvalidOrdersAndPreservesAnActiveTurnOnRestart() {
        assertThrows(IllegalArgumentException.class, () -> phase.startPhase(List.of()));
        assertThrows(IllegalArgumentException.class, () -> phase.startPhase(List.of(PlayerColor.RED)));
        assertThrows(IllegalArgumentException.class, () -> phase.startPhase(List.of(PlayerColor.RED, PlayerColor.RED)));
        assertThrows(IllegalArgumentException.class,
                () -> phase.startPhase(List.of(PlayerColor.RED, PlayerColor.GREEN)));
        assertState();

        phase.startPhase(ORDER);
        phase.buyResources(PlayerColor.BLUE, List.of());
        assertThrows(IllegalStateException.class, () -> phase.startPhase(ORDER));
        assertState("RED");
    }

    private void assertState(final String... remainingPlayers) {
        JSONObject state = new JSONObject(phase.getState());
        assertEquals("BUY_RESOURCES", state.getString("phase"));
        assertEquals(remainingPlayers.length == 0 ? JSONObject.NULL : remainingPlayers[0], state.get("currentPlayer"));
        assertEquals(List.of(remainingPlayers), state.getJSONArray("remainingPlayers").toList());
    }

    private static final class TestBoard implements PlayerBoardAccess {
        private final List<List<Resource>> requests = new ArrayList<>();
        private Optional<RequestError> rejection = Optional.empty();

        @Override
        public Optional<RequestError> buyResources(final List<Resource> requestedResources) {
            requests.add(requestedResources);
            return rejection;
        }

        @Override
        public Optional<PowerPlantNumber> bestPowerPlantNumber() {
            throw new UnsupportedOperationException();
        }

        @Override
        public int outstandingMoney() {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean hasEnoughMoney(final int amount) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void spendMoney(final int amount) {
            throw new UnsupportedOperationException();
        }

        @Override
        public int numberOfConnectableCities() {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean receivePowerPlant(final PowerPlant plant, final int price) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<RequestError> removePowerPlant(final PowerPlantNumber number,
                final List<Resource> removedResources) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<RequestError> usePowerPlants(final List<PowerPlantNumber> numbers,
                final List<Resource> resourcesToBurn) {
            throw new UnsupportedOperationException();
        }

        @Override
        public String state() {
            throw new UnsupportedOperationException();
        }
    }
}
