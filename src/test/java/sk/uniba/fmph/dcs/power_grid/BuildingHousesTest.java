package sk.uniba.fmph.dcs.power_grid;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class BuildingHousesTest {

    private static final List<PlayerColor> PLAYER_ORDER = List.of(PlayerColor.RED, PlayerColor.BLUE);

    private final TestBoard red = new TestBoard();
    private final TestBoard blue = new TestBoard();
    private final TestTowns towns = new TestTowns();
    private final BuildingHouses phase = new BuildingHouses(
            Map.of(PlayerColor.RED, red, PlayerColor.BLUE, blue), towns, 3);

    @Test
    public void chargesTheBuyerInReversePlayerOrder() {
        phase.startPhase(PLAYER_ORDER);

        assertTrue(phase.buyHouses(PlayerColor.RED, List.of("A")).isFailure());
        assertEquals(0, towns.requests);
        assertEquals(PhaseStatus.PHASE_CONTINUES, phase.buyHouses(PlayerColor.BLUE, List.of("B")).getValue());

        assertEquals(50, towns.lastBudget);
        assertEquals(30, blue.outstandingMoney());
        assertEquals(50, red.outstandingMoney());
        assertEquals("RED", new JSONObject(phase.getState()).getString("currentPlayer"));
    }

    @Test
    public void rejectedPurchaseKeepsTheBalanceAndLetsThePlayerRetry() {
        phase.startPhase(PLAYER_ORDER);
        RequestError rejection = new RequestError("This city has no available space.");
        towns.purchase = Result.failure(rejection);

        assertEquals(rejection, phase.buyHouses(PlayerColor.BLUE, List.of("A")).getError());
        assertEquals(50, blue.outstandingMoney());

        towns.purchase = Result.success(10);
        assertEquals(PhaseStatus.PHASE_CONTINUES, phase.buyHouses(PlayerColor.BLUE, List.of("B")).getValue());
        assertEquals(40, blue.outstandingMoney());
    }

    @Test
    public void emptyRequestsPassWithoutBuyingOrCharging() {
        phase.startPhase(PLAYER_ORDER);

        assertEquals(PhaseStatus.PHASE_CONTINUES, phase.buyHouses(PlayerColor.BLUE, List.of()).getValue());
        assertEquals(PhaseStatus.PHASE_ENDS, phase.buyHouses(PlayerColor.RED, List.of()).getValue());
        assertTrue(phase.buyHouses(PlayerColor.RED, List.of()).isFailure());

        assertEquals(0, towns.requests);
        assertEquals(50, blue.outstandingMoney());
        assertEquals(50, red.outstandingMoney());
        assertTrue(new JSONObject(phase.getState()).isNull("currentPlayer"));
    }

    @Test
    public void countsHousesAcrossRoundsAndEndsTheGameAfterTheLastPlayersPurchase() {
        phase.startPhase(PLAYER_ORDER);

        assertEquals(PhaseStatus.PHASE_CONTINUES,
                phase.buyHouses(PlayerColor.BLUE, List.of("A", "B")).getValue());
        assertEquals(PhaseStatus.PHASE_ENDS, phase.buyHouses(PlayerColor.RED, List.of("C")).getValue());

        phase.startPhase(PLAYER_ORDER);

        assertEquals(PhaseStatus.PHASE_CONTINUES, phase.buyHouses(PlayerColor.BLUE, List.of("D")).getValue());
        assertEquals(PhaseStatus.GAME_ENDS, phase.buyHouses(PlayerColor.RED, List.of("E")).getValue());
        assertEquals(10, red.outstandingMoney());
    }

    @Test
    public void rejectsOrdersThatOmitOrRepeatAPlayerOrIncludeAnUnknownPlayer() {
        assertThrows(IllegalArgumentException.class, () -> phase.startPhase(List.of()));
        assertThrows(IllegalArgumentException.class, () -> phase.startPhase(List.of(PlayerColor.BLUE)));
        assertThrows(IllegalArgumentException.class, () -> phase.startPhase(List.of(PlayerColor.BLUE, PlayerColor.BLUE)));
        assertThrows(IllegalArgumentException.class, () -> phase.startPhase(List.of(PlayerColor.BLUE, PlayerColor.GREEN)));

        phase.startPhase(PLAYER_ORDER);
        assertEquals(PhaseStatus.PHASE_CONTINUES, phase.buyHouses(PlayerColor.BLUE, List.of()).getValue());
        assertEquals(PhaseStatus.PHASE_ENDS, phase.buyHouses(PlayerColor.RED, List.of()).getValue());
    }

    @Test
    public void rejectsRestartingAnActivePhaseAndKeepsTheCurrentTurn() {
        phase.startPhase(PLAYER_ORDER);
        assertEquals(PhaseStatus.PHASE_CONTINUES, phase.buyHouses(PlayerColor.BLUE, List.of()).getValue());

        assertThrows(IllegalStateException.class, () -> phase.startPhase(PLAYER_ORDER));
        assertEquals(PhaseStatus.PHASE_ENDS, phase.buyHouses(PlayerColor.RED, List.of()).getValue());
    }

    private static final class TestTowns implements InterfaceTowns {
        private final Map<PlayerColor, Integer> houseCounts = new EnumMap<>(PlayerColor.class);
        private Result<Integer> purchase = Result.success(20);
        private int requests;
        private int lastBudget;

        @Override
        public Result<Integer> buyHouses(final PlayerColor player, final List<String> townNames, final int maxMoney) {
            requests++;
            lastBudget = maxMoney;
            if (purchase.isSuccess()) {
                houseCounts.merge(player, townNames.size(), Integer::sum);
            }
            return purchase;
        }

        @Override
        public int getNumberOfHouses(final PlayerColor player) {
            return houseCounts.getOrDefault(player, 0);
        }

        @Override
        public int getMaxNumberOfHouses() {
            return houseCounts.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        }

        @Override
        public void startStep2() {
            throw new UnsupportedOperationException();
        }

        @Override
        public void startStep3() {
            throw new UnsupportedOperationException();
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
