package sk.uniba.fmph.dcs.power_grid;

import java.util.List;
import java.util.Optional;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class PlayerBoardFacadeTest {

    private final PlayerComponents player = new PlayerComponents();
    private final PlayerBoardAccess board = new PlayerBoardFacade(player, player, player, () -> 2);

    @Test
    public void chargesForFuelOnlyAfterThePurchaseSucceeds() {
        RequestError error = new RequestError("Fuel cannot be stored.");
        player.purchase = Result.failure(error);

        assertEquals(Optional.of(error), board.buyResources(List.of(Resource.COAL)));
        assertEquals(50, board.outstandingMoney());
        assertEquals(50, player.availableMoney);

        player.purchase = Result.success(7);

        assertTrue(board.buyResources(List.of(Resource.COAL)).isEmpty());
        assertEquals(43, board.outstandingMoney());
    }

    @Test
    public void addsAndChargesForAPlantThatRequiresADiscard() {
        PowerPlant plant = new PowerPlant(new PowerPlantNumber(4), List.of(Resource.COAL), 2, 1);

        assertFalse(board.receivePowerPlant(plant, 8));
        assertEquals(Optional.of(plant.getNumber()), board.bestPowerPlantNumber());
        assertEquals(42, board.outstandingMoney());
    }

    @Test
    public void unaffordableAuctionLeavesTheBalanceAndPlantsUnchanged() {
        PowerPlant plant = new PowerPlant(new PowerPlantNumber(4), List.of(Resource.COAL), 2, 1);

        assertThrows(IllegalStateException.class, () -> board.receivePowerPlant(plant, 51));
        assertTrue(board.bestPowerPlantNumber().isEmpty());
        assertEquals(50, board.outstandingMoney());
    }

    @Test
    public void paysOnlyForOwnedHousesAfterFuelIsUsedSuccessfully() {
        RequestError error = new RequestError("Fuel is missing.");
        List<PowerPlantNumber> plants = List.of(new PowerPlantNumber(20));
        List<Resource> fuel = List.of(Resource.COAL);
        player.production = Result.failure(error);

        assertEquals(Optional.of(error), board.usePowerPlants(plants, fuel));
        assertEquals(-1, player.paidForTowns);

        player.production = Result.success(5);

        assertTrue(board.usePowerPlants(plants, fuel).isEmpty());
        assertEquals(2, player.paidForTowns);
    }

    private static final class PlayerComponents
            implements PlayerMoneyAccess, PlayerPowerPlantsAccess, PlayerResourcesAccess {

        private int balance = 50;
        private int availableMoney;
        private int paidForTowns = -1;
        private PowerPlant plant;
        private Result<Integer> purchase;
        private Result<Integer> production;

        @Override
        public PlayerColor getColor() {
            return PlayerColor.RED;
        }

        @Override
        public int getCurrentMoney() {
            return balance;
        }

        @Override
        public boolean hasEnoughMoney(final int amount) {
            return balance >= amount;
        }

        @Override
        public void spendMoney(final int amount) {
            balance -= amount;
        }

        @Override
        public void receiveMoney(final int numberOfTowns) {
            paidForTowns = numberOfTowns;
        }

        @Override
        public Optional<PowerPlantNumber> bestPowerPlant() {
            return Optional.ofNullable(plant).map(PowerPlant::getNumber);
        }

        @Override
        public List<PowerPlant> getPowerPlants() {
            return plant == null ? List.of() : List.of(plant);
        }

        @Override
        public boolean receivePowerPlant(final PowerPlant receivedPlant) {
            plant = receivedPlant;
            return false;
        }

        @Override
        public List<Resource> getResources() {
            return List.of();
        }

        @Override
        public int numberOfConnectableCities() {
            return 0;
        }

        @Override
        public Optional<RequestError> removePowerPlant(final PowerPlantNumber number,
                final List<Resource> removedResources) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Result<Integer> buyResources(final List<Resource> requestedResources, final int budget) {
            availableMoney = budget;
            return purchase;
        }

        @Override
        public Result<Integer> usePowerPlant(final List<PowerPlantNumber> numbers,
                final List<Resource> resourcesToBurn) {
            return production;
        }
    }
}
