package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.json.JSONObject;

/**
 * Coordinates bureaucracy turns, pays players via their boards, and updates markets at the end of the phase.
 */
public final class Bureaucracy implements BureaucracyPhase {

    private final Map<PlayerColor, PlayerBoardAccess> playerBoards;
    private final ResourceMarket resourceMarket;
    private final PowerPlantMarketAccess powerPlantMarket;
    private final Deque<PlayerColor> remainingPlayers = new ArrayDeque<>();

    /**
     * Creates a reusable bureaucracy phase backed by the player boards and markets.
     *
     * @param playerBoards the boards used to burn fuel and pay players
     * @param resourceMarket the resource market refilled when the phase ends
     * @param powerPlantMarket the power plant market updated when the phase ends
     * @throws NullPointerException if any argument or map key/value is null
     */
    public Bureaucracy(final Map<PlayerColor, ? extends PlayerBoardAccess> playerBoards,
            final ResourceMarket resourceMarket, final PowerPlantMarketAccess powerPlantMarket) {
        this.playerBoards = Map.copyOf(Objects.requireNonNull(playerBoards, "playerBoards must not be null"));
        this.resourceMarket = Objects.requireNonNull(resourceMarket, "resourceMarket must not be null");
        this.powerPlantMarket = Objects.requireNonNull(powerPlantMarket, "powerPlantMarket must not be null");
    }

    @Override
    public synchronized void startPhase(final List<PlayerColor> playerOrder) {
        List<PlayerColor> order = List.copyOf(playerOrder);
        if (order.isEmpty() || order.size() != playerBoards.size()
                || !new HashSet<>(order).equals(playerBoards.keySet())) {
            throw new IllegalArgumentException("The player order must list every player exactly once.");
        }
        if (!remainingPlayers.isEmpty()) {
            throw new IllegalStateException("The bureaucracy phase is already active.");
        }
        remainingPlayers.addAll(order);
    }

    @Override
    public synchronized Result<PhaseStatus> usePowerPlants(final PlayerColor player,
            final List<PowerPlantNumber> powerPlantNumbers, final List<Resource> resourcesToBurn) {
        PlayerColor currentPlayer = remainingPlayers.peekFirst();
        if (currentPlayer == null) {
            return Result.failure(new RequestError("The bureaucracy phase is not active."));
        }
        if (currentPlayer != player) {
            return Result.failure(new RequestError("It is " + currentPlayer + "'s turn in bureaucracy."));
        }
        if (powerPlantNumbers == null || powerPlantNumbers.stream().anyMatch(Objects::isNull)) {
            return Result.failure(new RequestError("The power plant list and its entries are required."));
        }
        if (resourcesToBurn == null || resourcesToBurn.stream().anyMatch(Objects::isNull)) {
            return Result.failure(new RequestError("The resource list and its entries are required."));
        }

        Optional<RequestError> error = playerBoards.get(player)
                .usePowerPlants(List.copyOf(powerPlantNumbers), List.copyOf(resourcesToBurn));
        if (error.isPresent()) {
            return Result.failure(error.get());
        }

        remainingPlayers.removeFirst();
        if (remainingPlayers.isEmpty()) {
            return Result.success(PhaseStatus.PHASE_ENDS);
        }
        return Result.success(PhaseStatus.PHASE_CONTINUES);
    }

    @Override
    public synchronized void updatePowerPlantMarket() {
        powerPlantMarket.prepareNextTurn();
    }

    @Override
    public synchronized void refillResourceMarket() {
        resourceMarket.refill();
    }

    @Override
    public synchronized String getState() {
        PlayerColor currentPlayer = remainingPlayers.peekFirst();
        return new JSONObject()
                .put("phase", GamePhase.BUREAUCRACY.name())
                .put("currentPlayer", currentPlayer == null ? JSONObject.NULL : currentPlayer.name())
                .put("remainingPlayers", remainingPlayers.stream().map(PlayerColor::name).toList())
                .toString();
    }
}
