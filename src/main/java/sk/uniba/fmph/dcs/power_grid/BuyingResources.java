package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.json.JSONObject;

/** Coordinates buying turns and delegates each purchase to the current player's board. */
public final class BuyingResources implements ResourceBuyingPhase {

    private final Map<PlayerColor, PlayerBoardAccess> playerBoards;
    private final Deque<PlayerColor> remainingPlayers = new ArrayDeque<>();

    /**
     * Creates a reusable phase for the participating players.
     * @param playerBoards the board responsible for each player's purchases
     * @throws NullPointerException if the map, a player, or a board is null
     */
    public BuyingResources(final Map<PlayerColor, ? extends PlayerBoardAccess> playerBoards) {
        this.playerBoards = Map.copyOf(playerBoards);
    }

    @Override
    public synchronized void startPhase(final List<PlayerColor> playerOrder) {
        List<PlayerColor> order = List.copyOf(playerOrder);
        if (order.isEmpty() || order.size() != playerBoards.size()
                || !new HashSet<>(order).equals(playerBoards.keySet())) {
            throw new IllegalArgumentException("The player order must list every player exactly once.");
        }
        if (!remainingPlayers.isEmpty()) {
            throw new IllegalStateException("The resource-buying phase is already active.");
        }
        remainingPlayers.addAll(order.reversed());
    }

    @Override
    public synchronized Result<PhaseStatus> buyResources(final PlayerColor player,
            final List<Resource> requestedResources) {
        PlayerColor currentPlayer = remainingPlayers.peekFirst();
        if (currentPlayer == null) {
            return Result.failure(new RequestError("The resource-buying phase is not active."));
        }
        if (currentPlayer != player) {
            return Result.failure(new RequestError("It is " + currentPlayer + "'s turn to buy resources."));
        }
        if (requestedResources == null || requestedResources.stream().anyMatch(Objects::isNull)) {
            return Result.failure(new RequestError("The resource list and its entries are required."));
        }
        if (!requestedResources.isEmpty()) {
            Optional<RequestError> error = playerBoards.get(player).buyResources(List.copyOf(requestedResources));
            if (error.isPresent()) {
                return Result.failure(error.get());
            }
        }
        remainingPlayers.removeFirst();
        return Result.success(remainingPlayers.isEmpty() ? PhaseStatus.PHASE_ENDS : PhaseStatus.PHASE_CONTINUES);
    }

    @Override
    public synchronized String getState() {
        PlayerColor currentPlayer = remainingPlayers.peekFirst();
        return new JSONObject()
                .put("phase", GamePhase.BUY_RESOURCES.name())
                .put("currentPlayer", currentPlayer == null ? JSONObject.NULL : currentPlayer.name())
                .put("remainingPlayers", remainingPlayers.stream().map(PlayerColor::name).toList())
                .toString();
    }
}
