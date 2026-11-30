package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class GameControllerTest {

    private static final List<PlayerColor> INITIAL_ORDER = List.of(PlayerColor.RED, PlayerColor.BLUE);
    private static final List<PlayerColor> FIRST_ROUND_ORDER = INITIAL_ORDER.reversed();
    private static final PowerPlantNumber PLANT = new PowerPlantNumber(5);

    @Test
    public void rejectsInvalidBidsAndActionsInTheWrongPhase() {
        TestGame game = new TestGame(18);
        PowerGridRulesGameInterface adapter = new PowerGridGameAdapter(game.controller,
                Map.of(1, PlayerColor.RED, 2, PlayerColor.BLUE));

        assertTrue(adapter.selectPowerPlantToBid(1, PLANT.getNumber(), 0).isFailure());
        assertTrue(adapter.bidForCurrentPowerPlant(1, -1).isFailure());
        assertTrue(adapter.buyHouses(1, List.of("Essen")).isFailure());
        assertEquals(0, game.bidRequests);
        assertEquals(0, game.towns.getMaxNumberOfHouses());
        assertEquals(50, game.redMoney.getCurrentMoney());
        assertEquals(GamePhase.AUCTION_POWER_PLANTS.name(), game.state().getString("phase"));
    }

    @Test
    public void rejectedPurchaseKeepsThePlayersTurnAndBalance() {
        TestGame game = new TestGame(18);
        game.finishAuction();
        game.passResourceBuying();
        RequestError error = new RequestError("The city has no available space.");
        game.towns.purchaseError = error;

        assertEquals(Optional.of(error), game.controller.buyHouses(PlayerColor.RED, List.of("Essen")));
        assertEquals("RED", game.currentPlayer());
        assertEquals(50, game.redMoney.getCurrentMoney());

        game.towns.purchaseError = null;
        assertTrue(game.controller.buyHouses(PlayerColor.RED, List.of("Essen")).isEmpty());
        assertEquals(40, game.redMoney.getCurrentMoney());
        assertEquals("BLUE", game.currentPlayer());
    }

    @Test
    public void reordersAfterTheFirstAuctionAndBeforeStartingTheNextRound() {
        TestGame game = new TestGame(18);
        assertEquals(INITIAL_ORDER, game.auctionOrder);
        assertTrue(game.firstAuction);

        game.finishAuction();
        assertEquals(List.of("BLUE", "RED"), game.state().getJSONArray("playerOrder").toList());
        assertEquals("RED", game.currentPlayer());
        game.passResourceBuying();
        game.passBuilding();
        assertEquals(FIRST_ROUND_ORDER, game.bureaucracyOrder);

        game.nextOrder = INITIAL_ORDER;
        game.finishBureaucracy();
        assertEquals(2, game.state().getInt("round"));
        assertEquals(INITIAL_ORDER, game.auctionOrder);
        assertFalse(game.firstAuction);

        game.nextOrder = FIRST_ROUND_ORDER;
        game.finishAuction();
        assertEquals(2, game.reorderCalls);
        assertEquals(List.of("RED", "BLUE"), game.state().getJSONArray("playerOrder").toList());
        assertEquals("BLUE", game.currentPlayer());
    }

    @Test
    public void finalBuildingTurnEndsTheGameWithoutStartingBureaucracy() {
        TestGame game = new TestGame(1);
        game.finishAuction();
        game.passResourceBuying();

        assertTrue(game.controller.buyHouses(PlayerColor.RED, List.of("Essen")).isEmpty());
        assertEquals(GamePhase.BUY_HOUSES.name(), game.state().getString("phase"));
        assertTrue(game.controller.buyHouses(PlayerColor.BLUE, List.of()).isEmpty());

        assertEquals(GamePhase.GAME_END.name(), game.state().getString("phase"));
        assertEquals(List.of("RED", "BLUE"), game.state().getJSONArray("gameResult").toList());
        assertTrue(game.bureaucracyOrder.isEmpty());
        assertTrue(game.marketEvents.isEmpty());
        assertTrue(game.controller.usePowerPlants(PlayerColor.RED, List.of(), List.of()).isPresent());
        assertEquals(40, game.redMoney.getCurrentMoney());
    }

    @Test
    public void usesStepTwoRefillRatesBeforeApplyingStepThreeFromBureaucracy() {
        TestGame game = new TestGame(18);
        game.finishAuction();
        game.passResourceBuying();
        game.passBuilding();
        assertEquals(1, game.state().getInt("step"));

        game.drawStepThreeInBureaucracy = true;
        game.finishBureaucracy();

        assertEquals(List.of("market update", "step 2", "refill", "step 3"), game.marketEvents);
        assertEquals(2, new JSONObject(game.resourceMarket.toString()).getInt("coal"));
        assertEquals(3, game.state().getInt("step"));
        assertEquals(GamePhase.AUCTION_POWER_PLANTS.name(), game.state().getString("phase"));
    }

    private static final class TestGame implements AuctionPhase, BureaucracyPhase,
            PlayerOrderAccess, InterfacePowerPlantMarketSteps {

        private final TestTowns towns = new TestTowns();
        private final PlayerMoneyAccess redMoney = new PlayerMoney(PlayerColor.RED);
        private final List<String> marketEvents = new ArrayList<>();
        private final ResourceMarket resourceMarket = createResourceMarket();
        private final GameController controller;
        private List<PlayerColor> nextOrder = FIRST_ROUND_ORDER;
        private List<PlayerColor> auctionOrder;
        private List<PlayerColor> bureaucracyOrder = List.of();
        private boolean firstAuction;
        private boolean drawStepThreeInBureaucracy;
        private boolean stepThreePending;
        private int bidRequests;
        private int reorderCalls;
        private int remainingPlantUsers;

        private TestGame(final int gameEndHouseCount) {
            PlayerMoneyAccess blueMoney = new PlayerMoney(PlayerColor.BLUE);
            EmptyPlayerComponents components = new EmptyPlayerComponents();
            Map<PlayerColor, PlayerBoardAccess> boards = Map.of(
                    PlayerColor.RED, new PlayerBoardFacade(redMoney, components, components,
                            () -> towns.getNumberOfHouses(PlayerColor.RED)),
                    PlayerColor.BLUE, new PlayerBoardFacade(blueMoney, components, components,
                            () -> towns.getNumberOfHouses(PlayerColor.BLUE)));
            controller = new GameController(this, new BuyingResources(boards),
                    new BuildingHouses(boards, towns, gameEndHouseCount), this, this,
                    new CheckAndBumpStep(towns, resourceMarket, this, boards.size()), INITIAL_ORDER);
        }

        private JSONObject state() {
            return new JSONObject(controller.getState());
        }

        private String currentPlayer() {
            return state().getJSONObject("phaseState").getString("currentPlayer");
        }

        private void finishAuction() {
            assertTrue(controller.selectPowerPlantToBid(auctionOrder.getFirst(), PLANT, PLANT.getNumber()).isEmpty());
        }

        private void passResourceBuying() {
            for (PlayerColor player : FIRST_ROUND_ORDER.reversed()) {
                assertTrue(controller.buyResources(player, List.of()).isEmpty());
            }
        }

        private void passBuilding() {
            for (PlayerColor player : FIRST_ROUND_ORDER.reversed()) {
                assertTrue(controller.buyHouses(player, List.of()).isEmpty());
            }
        }

        private void finishBureaucracy() {
            assertFalse(bureaucracyOrder.isEmpty());
            for (PlayerColor player : bureaucracyOrder) {
                assertTrue(controller.usePowerPlants(player, List.of(), List.of()).isEmpty());
            }
        }

        @Override
        public void startPhase(final List<PlayerColor> order, final boolean firstRound) {
            auctionOrder = List.copyOf(order);
            firstAuction = firstRound;
        }

        @Override
        public Result<PhaseStatus> selectPowerPlantToBid(final PlayerColor player,
                final PowerPlantNumber number, final int firstBid) {
            bidRequests++;
            return Result.success(PhaseStatus.PHASE_ENDS);
        }

        @Override
        public Result<PhaseStatus> doNotWantPowerPlant(final PlayerColor player) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Result<PhaseStatus> bidForCurrentPowerPlant(final PlayerColor player, final int bid) {
            bidRequests++;
            return Result.success(PhaseStatus.PHASE_CONTINUES);
        }

        @Override
        public Result<PhaseStatus> doNotBidForCurrentPowerPlant(final PlayerColor player) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Result<PhaseStatus> removePowerPlant(final PlayerColor player, final PowerPlantNumber number,
                final List<Resource> resources) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void startPhase(final List<PlayerColor> playerOrder) {
            bureaucracyOrder = List.copyOf(playerOrder);
            remainingPlantUsers = playerOrder.size();
        }

        @Override
        public Result<PhaseStatus> usePowerPlants(final PlayerColor player, final List<PowerPlantNumber> numbers,
                final List<Resource> resources) {
            remainingPlantUsers--;
            return Result.success(remainingPlantUsers == 0 ? PhaseStatus.PHASE_ENDS : PhaseStatus.PHASE_CONTINUES);
        }

        @Override
        public void updatePowerPlantMarket() {
            marketEvents.add("market update");
            stepThreePending = drawStepThreeInBureaucracy;
        }

        @Override
        public void refillResourceMarket() {
            marketEvents.add("refill");
            resourceMarket.refill();
        }

        @Override
        public String getState() {
            return "{}";
        }

        @Override
        public List<PlayerColor> reorder() {
            reorderCalls++;
            return nextOrder;
        }

        @Override
        public List<PlayerColor> gameResult() {
            return INITIAL_ORDER;
        }

        @Override
        public void startStep2() {
            marketEvents.add("step 2");
        }

        @Override
        public boolean isStep3Start() {
            return stepThreePending;
        }

        @Override
        public void startStep3() {
            marketEvents.add("step 3");
            stepThreePending = false;
        }
    }

    private static ResourceMarket createResourceMarket() {
        ResourcePoolFake pool = new ResourcePoolFake();
        pool.pool.addAll(Collections.nCopies(12, Resource.COAL));
        return new ResourceMarket(pool, List.of(), Map.of(1, coalRefill(1), 2, coalRefill(2), 3, coalRefill(3)));
    }

    private static Map<Resource, Integer> coalRefill(final int quantity) {
        return Map.of(Resource.COAL, quantity, Resource.OIL, 0, Resource.GARBAGE, 0, Resource.URANIUM, 0);
    }

    private static final class TestTowns implements InterfaceTowns {
        private final Map<PlayerColor, Integer> houses = new EnumMap<>(PlayerColor.class);
        private RequestError purchaseError;

        @Override
        public Result<Integer> buyHouses(final PlayerColor player, final List<String> names, final int budget) {
            if (purchaseError != null) {
                return Result.failure(purchaseError);
            }
            houses.merge(player, names.size(), Integer::sum);
            return Result.success(10 * names.size());
        }

        @Override
        public int getNumberOfHouses(final PlayerColor player) {
            return houses.getOrDefault(player, 0);
        }

        @Override
        public int getMaxNumberOfHouses() {
            return houses.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        }

        @Override
        public void startStep2() {
        }

        @Override
        public void startStep3() {
        }
    }

    private static final class EmptyPlayerComponents implements PlayerPowerPlantsAccess, PlayerResourcesAccess {
        @Override
        public Optional<PowerPlantNumber> bestPowerPlant() {
            return Optional.empty();
        }

        @Override
        public List<PowerPlant> getPowerPlants() {
            return List.of();
        }

        @Override
        public boolean receivePowerPlant(final PowerPlant plant) {
            throw new UnsupportedOperationException();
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
        public Optional<RequestError> removePowerPlant(final PowerPlantNumber number, final List<Resource> resources) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Result<Integer> buyResources(final List<Resource> resources, final int budget) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Result<Integer> usePowerPlant(final List<PowerPlantNumber> numbers, final List<Resource> resources) {
            throw new UnsupportedOperationException();
        }
    }
}
