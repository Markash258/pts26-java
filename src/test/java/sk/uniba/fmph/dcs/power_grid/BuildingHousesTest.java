package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class BuildingHousesTest {

    private final TestBoard red = new TestBoard();
    private final TestBoard blue = new TestBoard();
    private final TestTowns towns = new TestTowns();
    private final List<Integer> marketUpdates = new ArrayList<>();
    private final BuildingHouses phase = new BuildingHouses(
            Map.of(PlayerColor.RED, red, PlayerColor.BLUE, blue), towns, marketUpdates::add, 2);

    @Test
    public void chargesTheBuyerAndUpdatesTheMarketInReversePlayerOrder() {
        phase.startPhase(List.of(PlayerColor.RED, PlayerColor.BLUE));

        assertTrue(phase.buyHouses(PlayerColor.RED, List.of("A")).isFailure());
        assertEquals(0, towns.requests);
        assertEquals(PhaseStatus.PHASE_CONTINUES, phase.buyHouses(PlayerColor.BLUE, List.of("B")).getValue());

        assertEquals(50, towns.lastBudget);
        assertEquals(30, blue.outstandingMoney());
        assertEquals(50, red.outstandingMoney());
        assertEquals(List.of(1), marketUpdates);
        assertEquals("RED", new JSONObject(phase.getState()).getString("currentPlayer"));
    }

    @Test
    public void rejectedPurchaseKeepsTheBalanceAndLetsThePlayerRetry() {
        phase.startPhase(List.of(PlayerColor.BLUE));
        RequestError rejection = new RequestError("This city has no available space.");
        towns.purchase = Result.failure(rejection);

        assertEquals(rejection, phase.buyHouses(PlayerColor.BLUE, List.of("A")).getError());
        assertEquals(50, blue.outstandingMoney());
        assertTrue(marketUpdates.isEmpty());

        towns.purchase = Result.success(10);
        assertEquals(PhaseStatus.PHASE_ENDS, phase.buyHouses(PlayerColor.BLUE, List.of("B")).getValue());
        assertEquals(40, blue.outstandingMoney());
    }

    @Test
    public void emptyRequestsPassWithoutChargingOrUpdatingTheMarket() {
        phase.startPhase(List.of(PlayerColor.RED, PlayerColor.BLUE));

        assertEquals(PhaseStatus.PHASE_CONTINUES, phase.buyHouses(PlayerColor.BLUE, List.of()).getValue());
        assertEquals(PhaseStatus.PHASE_ENDS, phase.buyHouses(PlayerColor.RED, List.of()).getValue());
        assertTrue(phase.buyHouses(PlayerColor.RED, List.of()).isFailure());

        assertEquals(0, towns.requests);
        assertEquals(50, blue.outstandingMoney());
        assertEquals(50, red.outstandingMoney());
        assertTrue(marketUpdates.isEmpty());
        assertTrue(new JSONObject(phase.getState()).isNull("currentPlayer"));
    }

    @Test
    public void reachingTheHouseThresholdEndsTheGameAfterTheLastTurn() {
        phase.startPhase(List.of(PlayerColor.RED, PlayerColor.BLUE));

        assertEquals(PhaseStatus.PHASE_CONTINUES,
                phase.buyHouses(PlayerColor.BLUE, List.of("A", "B")).getValue());
        assertEquals(PhaseStatus.GAME_ENDS, phase.buyHouses(PlayerColor.RED, List.of()).getValue());
        assertEquals(List.of(2), marketUpdates);
    }

    private static final class TestTowns implements TownsAccess {
        private Result<Integer> purchase = Result.success(20);
        private int largestNetwork;
        private int requests;
        private int lastBudget;

        @Override
        public Result<Integer> buyHouses(final PlayerColor player, final List<String> townNames, final int maxMoney) {
            requests++;
            lastBudget = maxMoney;
            if (purchase.isSuccess()) {
                largestNetwork = Math.max(largestNetwork, townNames.size());
            }
            return purchase;
        }

        @Override
        public int getMaxNumberOfHouses() {
            return largestNetwork;
        }
    }

    private static final class TestBoard implements PlayerBoardAccess {
        private int balance = 50;

        @Override
        public int outstandingMoney() {
            return balance;
        }

        @Override
        public void spendMoney(final int amount) {
            balance -= amount;
        }

        @Override
        public boolean hasEnoughMoney(final int amount) {
            return amount >= 0 && balance >= amount;
        }

        @Override
        public Optional<PowerPlantNumber> bestPowerPlantNumber() {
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
        public Optional<RequestError> buyResources(final List<Resource> requestedResources) {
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
