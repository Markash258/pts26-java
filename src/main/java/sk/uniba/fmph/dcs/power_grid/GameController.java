package sk.uniba.fmph.dcs.power_grid;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import org.json.JSONObject;

/** Routes game requests and advances the shared phases of a Power Grid game. */
public final class GameController implements GameControllerAccess {

    private final AuctionPhase auction;
    private final ResourceBuyingPhase buyingResources;
    private final BuildingHouses buildingHouses;
    private final BureaucracyPhase bureaucracy;
    private final PlayerOrderAccess playerOrderAccess;
    private final CheckAndBumpStep steps;
    private List<PlayerColor> playerOrder;
    private List<PlayerColor> gameResult = List.of();
    private GamePhase phase = GamePhase.AUCTION_POWER_PLANTS;
    private int round = 1;

    /**
     * Starts a game and opens the first auction with the order chosen at setup.
     * Configure all collaborators for the same game and participating players.
     *
     * @param auction the plant auction phase
     * @param buyingResources the resource buying phase
     * @param buildingHouses the house building phase
     * @param bureaucracy the power generation and market maintenance phase
     * @param playerOrderAccess the player order and final ranking calculator
     * @param steps the step coordinator for the game
     * @param initialPlayerOrder the unique players in their initial order
     * @throws IllegalArgumentException if the initial order is empty or contains duplicates
     */
    public GameController(final AuctionPhase auction, final ResourceBuyingPhase buyingResources,
            final BuildingHouses buildingHouses, final BureaucracyPhase bureaucracy,
            final PlayerOrderAccess playerOrderAccess, final CheckAndBumpStep steps,
            final List<PlayerColor> initialPlayerOrder) {
        this.auction = Objects.requireNonNull(auction, "auction");
        this.buyingResources = Objects.requireNonNull(buyingResources, "buyingResources");
        this.buildingHouses = Objects.requireNonNull(buildingHouses, "buildingHouses");
        this.bureaucracy = Objects.requireNonNull(bureaucracy, "bureaucracy");
        this.playerOrderAccess = Objects.requireNonNull(playerOrderAccess, "playerOrderAccess");
        this.steps = Objects.requireNonNull(steps, "steps");
        this.playerOrder = List.copyOf(initialPlayerOrder);
        if (playerOrder.isEmpty() || new HashSet<>(playerOrder).size() != playerOrder.size()) {
            throw new IllegalArgumentException("The initial order must list every player exactly once.");
        }
        auction.startPhase(playerOrder, true);
    }

    @Override
    public synchronized Optional<RequestError> selectPowerPlantToBid(final PlayerColor player,
            final PowerPlantNumber powerPlantNumber, final int firstBid) {
        if (firstBid <= 0) {
            return Optional.of(new RequestError("A bid must be positive."));
        }
        return applyAction(GamePhase.AUCTION_POWER_PLANTS,
                () -> auction.selectPowerPlantToBid(player, powerPlantNumber, firstBid));
    }

    @Override
    public synchronized Optional<RequestError> doNotWantPowerPlant(final PlayerColor player) {
        return applyAction(GamePhase.AUCTION_POWER_PLANTS, () -> auction.doNotWantPowerPlant(player));
    }

    @Override
    public synchronized Optional<RequestError> bidForCurrentPowerPlant(final PlayerColor player, final int bid) {
        if (bid <= 0) {
            return Optional.of(new RequestError("A bid must be positive."));
        }
        return applyAction(GamePhase.AUCTION_POWER_PLANTS, () -> auction.bidForCurrentPowerPlant(player, bid));
    }

    @Override
    public synchronized Optional<RequestError> doNotBidForCurrentPowerPlant(final PlayerColor player) {
        return applyAction(GamePhase.AUCTION_POWER_PLANTS, () -> auction.doNotBidForCurrentPowerPlant(player));
    }

    @Override
    public synchronized Optional<RequestError> removePowerPlant(final PlayerColor player,
            final PowerPlantNumber powerPlantNumber, final List<Resource> removedResources) {
        return applyAction(GamePhase.AUCTION_POWER_PLANTS,
                () -> auction.removePowerPlant(player, powerPlantNumber, removedResources));
    }

    @Override
    public synchronized Optional<RequestError> buyResources(final PlayerColor player,
            final List<Resource> resources) {
        return applyAction(GamePhase.BUY_RESOURCES, () -> buyingResources.buyResources(player, resources));
    }

    @Override
    public synchronized Optional<RequestError> buyHouses(final PlayerColor player, final List<String> townNames) {
        return applyAction(GamePhase.BUY_HOUSES, () -> buildingHouses.buyHouses(player, townNames));
    }

    @Override
    public synchronized Optional<RequestError> usePowerPlants(final PlayerColor player,
            final List<PowerPlantNumber> powerPlantNumbers, final List<Resource> resourcesToBurn) {
        return applyAction(GamePhase.BUREAUCRACY,
                () -> bureaucracy.usePowerPlants(player, powerPlantNumbers, resourcesToBurn));
    }

    @Override
    public synchronized String getState() {
        JSONObject state = new JSONObject()
                .put("phase", phase.name())
                .put("round", round)
                .put("step", steps.getStep())
                .put("playerOrder", playerOrder.stream().map(PlayerColor::name).toList());
        switch (phase) {
            case AUCTION_POWER_PLANTS -> state.put("phaseState", new JSONObject(auction.getState()));
            case BUY_RESOURCES -> state.put("phaseState", new JSONObject(buyingResources.getState()));
            case BUY_HOUSES -> state.put("phaseState", new JSONObject(buildingHouses.getState()));
            case BUREAUCRACY -> state.put("phaseState", new JSONObject(bureaucracy.getState()));
            case GAME_END -> state.put("gameResult", gameResult.stream().map(PlayerColor::name).toList());
            default -> throw new IllegalStateException("Unsupported game phase: " + phase);
        }
        return state.toString();
    }

    private Optional<RequestError> applyAction(final GamePhase actionPhase,
            final Supplier<Result<PhaseStatus>> action) {
        if (phase != actionPhase) {
            return Optional.of(new RequestError("This action is unavailable during " + phase + "."));
        }
        Result<PhaseStatus> result = action.get();
        if (result.isFailure()) {
            return Optional.of(result.getError());
        }
        PhaseStatus status = result.getValue();
        switch (status) {
            case PHASE_CONTINUES -> { }
            case PHASE_ENDS -> advancePhase();
            case GAME_ENDS -> {
                gameResult = List.copyOf(playerOrderAccess.gameResult());
                phase = GamePhase.GAME_END;
            }
            default -> throw new IllegalStateException("Unsupported phase status: " + status);
        }
        return Optional.empty();
    }

    private void advancePhase() {
        switch (phase) {
            case AUCTION_POWER_PLANTS -> {
                steps.checkAndBumpToStep3();
                if (round == 1) {
                    playerOrder = List.copyOf(playerOrderAccess.reorder());
                }
                buyingResources.startPhase(playerOrder);
                phase = GamePhase.BUY_RESOURCES;
            }
            case BUY_RESOURCES -> {
                buildingHouses.startPhase(playerOrder);
                phase = GamePhase.BUY_HOUSES;
            }
            case BUY_HOUSES -> {
                steps.checkAndBumpToStep2();
                bureaucracy.startPhase(playerOrder);
                phase = GamePhase.BUREAUCRACY;
            }
            case BUREAUCRACY -> finishRound();
            case GAME_END -> throw new IllegalStateException("The game has already ended.");
            default -> throw new IllegalStateException("Cannot advance from phase: " + phase);
        }
    }

    private void finishRound() {
        bureaucracy.updatePowerPlantMarket();
        steps.checkAndBumpToStep2();
        bureaucracy.refillResourceMarket();
        steps.checkAndBumpToStep3();
        playerOrder = List.copyOf(playerOrderAccess.reorder());
        auction.startPhase(playerOrder, false);
        round++;
        phase = GamePhase.AUCTION_POWER_PLANTS;
    }
}
