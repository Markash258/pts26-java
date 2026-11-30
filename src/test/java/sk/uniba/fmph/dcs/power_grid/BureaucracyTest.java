package sk.uniba.fmph.dcs.power_grid;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class BureaucracyTest {

    @Test
    public void runsTurnsInPlayerOrderAndDefersMarketUpdates() {
        final FakePlayerBoard red = new FakePlayerBoard();
        final FakePlayerBoard blue = new FakePlayerBoard();
        final ResourcePool pool = new ResourcePool(Map.of(Resource.COAL, 5, Resource.OIL, 5));
        final ResourceMarket resourceMarket = createResourceMarket(pool);
        final FakePowerPlantMarket plantMarket = new FakePowerPlantMarket();
        final Bureaucracy bureaucracy = new Bureaucracy(
                Map.of(PlayerColor.RED, red, PlayerColor.BLUE, blue),
                resourceMarket,
                plantMarket);

        bureaucracy.startPhase(List.of(PlayerColor.RED, PlayerColor.BLUE));

        final Result<PhaseStatus> firstTurn = bureaucracy.usePowerPlants(
                PlayerColor.RED, List.of(new PowerPlantNumber(4)), List.of(Resource.COAL, Resource.COAL));
        assertTrue(firstTurn.isSuccess());
        assertEquals(PhaseStatus.PHASE_CONTINUES, firstTurn.getValue());
        assertEquals(1, red.usePowerPlantsCalls);
        assertEquals(List.of(new PowerPlantNumber(4)), red.lastPlants);
        assertEquals(List.of(Resource.COAL, Resource.COAL), red.lastResources);
        assertEquals(0, plantMarket.prepareNextTurnCalls);
        assertEquals(5, new JSONObject(pool.getStateString()).getInt("coal"));

        final Result<PhaseStatus> secondTurn = bureaucracy.usePowerPlants(
                PlayerColor.BLUE, List.of(), List.of());
        assertTrue(secondTurn.isSuccess());
        assertEquals(PhaseStatus.PHASE_ENDS, secondTurn.getValue());
        assertEquals(1, blue.usePowerPlantsCalls);
        assertEquals(List.of(), blue.lastPlants);
        assertEquals(List.of(), blue.lastResources);
        assertEquals(0, plantMarket.prepareNextTurnCalls);
        assertEquals(5, new JSONObject(pool.getStateString()).getInt("coal"));

        bureaucracy.updatePowerPlantMarket();
        assertEquals(1, plantMarket.prepareNextTurnCalls);
        assertEquals(5, new JSONObject(pool.getStateString()).getInt("coal"));

        bureaucracy.refillResourceMarket();
        assertEquals(3, new JSONObject(pool.getStateString()).getInt("coal"));
        assertEquals(4, new JSONObject(pool.getStateString()).getInt("oil"));
    }

    @Test
    public void boardRejectionLeavesPlayerOnCurrentTurn() {
        final FakePlayerBoard red = new FakePlayerBoard();
        red.nextError = Optional.of(new RequestError("Not enough fuel."));
        final FakePowerPlantMarket plantMarket = new FakePowerPlantMarket();
        final Bureaucracy bureaucracy = new Bureaucracy(
                Map.of(PlayerColor.RED, red),
                createResourceMarket(new ResourcePool(Map.of())),
                plantMarket);

        bureaucracy.startPhase(List.of(PlayerColor.RED));

        final Result<PhaseStatus> rejected = bureaucracy.usePowerPlants(
                PlayerColor.RED, List.of(new PowerPlantNumber(4)), List.of(Resource.COAL));
        assertTrue(rejected.isFailure());
        assertEquals("Not enough fuel.", rejected.getError().getDescription());
        assertEquals(0, plantMarket.prepareNextTurnCalls);

        red.nextError = Optional.empty();
        final Result<PhaseStatus> retried = bureaucracy.usePowerPlants(PlayerColor.RED, List.of(), List.of());
        assertTrue(retried.isSuccess());
        assertEquals(PhaseStatus.PHASE_ENDS, retried.getValue());
        assertEquals(0, plantMarket.prepareNextTurnCalls);
    }

    @Test
    public void rejectsInactivePhaseWrongPlayerAndNullInputs() {
        final FakePlayerBoard red = new FakePlayerBoard();
        final FakePlayerBoard blue = new FakePlayerBoard();
        final Bureaucracy bureaucracy = new Bureaucracy(
                Map.of(PlayerColor.RED, red, PlayerColor.BLUE, blue),
                createResourceMarket(new ResourcePool(Map.of())),
                new FakePowerPlantMarket());

        assertTrue(bureaucracy.usePowerPlants(PlayerColor.RED, List.of(), List.of()).isFailure());

        bureaucracy.startPhase(List.of(PlayerColor.RED, PlayerColor.BLUE));

        assertTrue(bureaucracy.usePowerPlants(PlayerColor.BLUE, List.of(), List.of()).isFailure());
        assertTrue(bureaucracy.usePowerPlants(PlayerColor.RED, null, List.of()).isFailure());
        assertTrue(bureaucracy.usePowerPlants(PlayerColor.RED, Arrays.asList((PowerPlantNumber) null), List.of())
                .isFailure());
        assertTrue(bureaucracy.usePowerPlants(PlayerColor.RED, List.of(), null).isFailure());
        assertTrue(bureaucracy.usePowerPlants(PlayerColor.RED, List.of(), Arrays.asList((Resource) null))
                .isFailure());
        assertEquals(0, red.usePowerPlantsCalls);
    }

    @Test
    public void startPhaseValidatesOrderAndActiveState() {
        final Bureaucracy bureaucracy = new Bureaucracy(
                Map.of(PlayerColor.RED, new FakePlayerBoard(), PlayerColor.BLUE, new FakePlayerBoard()),
                createResourceMarket(new ResourcePool(Map.of())),
                new FakePowerPlantMarket());

        assertThrows(IllegalArgumentException.class, () -> bureaucracy.startPhase(List.of()));
        assertThrows(IllegalArgumentException.class, () -> bureaucracy.startPhase(List.of(PlayerColor.RED)));
        assertThrows(IllegalArgumentException.class,
                () -> bureaucracy.startPhase(List.of(PlayerColor.RED, PlayerColor.RED)));

        bureaucracy.startPhase(List.of(PlayerColor.RED, PlayerColor.BLUE));
        assertThrows(IllegalStateException.class,
                () -> bureaucracy.startPhase(List.of(PlayerColor.RED, PlayerColor.BLUE)));
    }

    @Test
    public void getStateReflectsInactiveAndActiveTurns() {
        final Bureaucracy bureaucracy = new Bureaucracy(
                Map.of(PlayerColor.RED, new FakePlayerBoard(), PlayerColor.BLUE, new FakePlayerBoard()),
                createResourceMarket(new ResourcePool(Map.of())),
                new FakePowerPlantMarket());

        final JSONObject before = new JSONObject(bureaucracy.getState());
        assertEquals("BUREAUCRACY", before.getString("phase"));
        assertTrue(before.isNull("currentPlayer"));
        assertEquals(0, before.getJSONArray("remainingPlayers").length());

        bureaucracy.startPhase(List.of(PlayerColor.RED, PlayerColor.BLUE));

        final JSONObject during = new JSONObject(bureaucracy.getState());
        assertEquals("RED", during.getString("currentPlayer"));
        final JSONArray queue = during.getJSONArray("remainingPlayers");
        assertEquals(2, queue.length());
        assertEquals("RED", queue.getString(0));
        assertEquals("BLUE", queue.getString(1));
    }

    private static ResourceMarket createResourceMarket(final ResourcePool pool) {
        final Map<Resource, Integer> stepPattern = Map.of(
                Resource.COAL, 2,
                Resource.OIL, 1,
                Resource.GARBAGE, 0,
                Resource.URANIUM, 0);
        return new ResourceMarket(pool, List.of(), Map.of(1, stepPattern, 2, stepPattern, 3, stepPattern));
    }
}
