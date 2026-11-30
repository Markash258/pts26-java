package sk.uniba.fmph.dcs.power_grid;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class DeterminePlayerOrderTest {
    private final TestBoard red = new TestBoard();
    private final TestBoard blue = new TestBoard();
    private final TestTowns towns = new TestTowns();
    private final DeterminePlayerOrder order = new DeterminePlayerOrder(
            Map.of(PlayerColor.RED, red, PlayerColor.BLUE, blue), towns);

    @Test
    public void moreHousesGoesFirst() {
        towns.houses.put(PlayerColor.RED, 2);
        towns.houses.put(PlayerColor.BLUE, 5);
        assertEquals(List.of(PlayerColor.BLUE, PlayerColor.RED), order.reorder());
    }

    @Test
    public void sameHousesBestPlantGoesFirst() {
        blue.bestPlant = 20;
        assertEquals(List.of(PlayerColor.BLUE, PlayerColor.RED), order.reorder());
    }

    @Test
    public void winnerPowersMostCitiesUpToTheirHouses() {
        red.capacity = 10;
        towns.houses.put(PlayerColor.RED, 3);
        blue.capacity = 4;
        towns.houses.put(PlayerColor.BLUE, 5);
        assertEquals(List.of(PlayerColor.BLUE, PlayerColor.RED), order.gameResult());
    }

    @Test
    public void samePoweredCitiesMoreMoneyWins() {
        blue.money = 60;
        assertEquals(List.of(PlayerColor.BLUE, PlayerColor.RED), order.gameResult());
    }

    @Test
    public void sameMoneyMoreHousesWins() {
        towns.houses.put(PlayerColor.BLUE, 1);
        assertEquals(List.of(PlayerColor.BLUE, PlayerColor.RED), order.gameResult());
    }

    private static final class TestTowns implements InterfaceTowns {
        private final Map<PlayerColor, Integer> houses = new EnumMap<>(PlayerColor.class);

        @Override
        public int getNumberOfHouses(final PlayerColor player) {
            return houses.getOrDefault(player, 0);
        }

        @Override
        public Result<Integer> buyHouses(final PlayerColor player, final List<String> townNames, final int maxMoney) {
            throw new UnsupportedOperationException();
        }

        @Override
        public int getMaxNumberOfHouses() {
            throw new UnsupportedOperationException();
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
        private int bestPlant;
        private int capacity;
        private int money = 50;

        @Override
        public Optional<PowerPlantNumber> bestPowerPlantNumber() {
            return bestPlant == 0 ? Optional.empty() : Optional.of(new PowerPlantNumber(bestPlant));
        }

        @Override
        public int numberOfConnectableCities() {
            return capacity;
        }

        @Override
        public int outstandingMoney() {
            return money;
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
