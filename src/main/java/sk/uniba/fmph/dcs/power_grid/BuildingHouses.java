package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.json.JSONObject;

/** Runs one house-building turn per player in reverse player order. */
public final class BuildingHouses {

    private final Map<PlayerColor, PlayerBoardAccess> playerBoards;
    private final InterfaceTowns towns;
    private final int gameEndHouseCount;
    private final Deque<PlayerColor> remainingPlayers = new ArrayDeque<>();

    /**
     * Creates a reusable phase backed by the game's boards and towns.
     *
     * @param playerBoards the boards used to read balances and collect payments
     * @param towns the shared towns that validate and place houses
     * @param gameEndHouseCount the number of houses in one network that triggers game end
     * @throws IllegalArgumentException if the game-end house count is not positive
     */
    public BuildingHouses(final Map<PlayerColor, ? extends PlayerBoardAccess> playerBoards,
            final InterfaceTowns towns, final int gameEndHouseCount) {
        if (gameEndHouseCount <= 0) {
            throw new IllegalArgumentException("The game-end house count must be positive.");
        }
        this.playerBoards = Map.copyOf(playerBoards);
        this.towns = Objects.requireNonNull(towns, "towns");
        this.gameEndHouseCount = gameEndHouseCount;
    }

    /**
     * Starts the phase with the last player in the round order.
     *
     * @param playerOrder all participating players from first to last
     * @throws IllegalArgumentException if the order is empty or omits, adds, or repeats a player
     * @throws IllegalStateException if the current phase still has turns remaining
     */
    public synchronized void startPhase(final List<PlayerColor> playerOrder) {
        List<PlayerColor> order = List.copyOf(playerOrder);
        if (order.isEmpty() || order.size() != playerBoards.size()
                || !new HashSet<>(order).equals(playerBoards.keySet())) {
            throw new IllegalArgumentException("The player order must list every player exactly once.");
        }
        if (!remainingPlayers.isEmpty()) {
            throw new IllegalStateException("The house-building phase is already active.");
        }
        remainingPlayers.addAll(order.reversed());
    }

    /**
     * Buys houses for the current player, or passes when the town list is empty.
     * A rejected request leaves the player on their current turn.
     *
     * @param player the player taking a turn
     * @param townNames the towns to buy in order, or an empty list to pass
     * @return the resulting phase status or the reason the request was rejected
     */
    public synchronized Result<PhaseStatus> buyHouses(final PlayerColor player, final List<String> townNames) {
        PlayerColor currentPlayer = remainingPlayers.peekFirst();
        if (currentPlayer == null) {
            return Result.failure(new RequestError("The house-building phase is not active."));
        }
        if (currentPlayer != player) {
            return Result.failure(new RequestError("It is " + currentPlayer + "'s turn to build houses."));
        }
        if (townNames == null || townNames.stream().anyMatch(Objects::isNull)) {
            return Result.failure(new RequestError("The town list and its town names are required."));
        }
        if (townNames.isEmpty()) {
            return finishTurn();
        }

        PlayerBoardAccess board = playerBoards.get(player);
        Result<Integer> purchase = towns.buyHouses(player, List.copyOf(townNames), board.outstandingMoney());
        if (purchase.isFailure()) {
            return Result.failure(purchase.getError());
        }

        board.spendMoney(purchase.getValue());
        return finishTurn();
    }

    /**
     * Serializes the current turn and queued players in build order.
     *
     * @return the JSON phase state
     */
    public synchronized String getState() {
        PlayerColor currentPlayer = remainingPlayers.peekFirst();
        return new JSONObject()
                .put("phase", GamePhase.BUY_HOUSES.name())
                .put("currentPlayer", currentPlayer == null ? JSONObject.NULL : currentPlayer.name())
                .put("remainingPlayers", remainingPlayers.stream().map(PlayerColor::name).toList())
                .toString();
    }

    private Result<PhaseStatus> finishTurn() {
        remainingPlayers.removeFirst();
        if (!remainingPlayers.isEmpty()) {
            return Result.success(PhaseStatus.PHASE_CONTINUES);
        }
        return Result.success(towns.getMaxNumberOfHouses() >= gameEndHouseCount
                ? PhaseStatus.GAME_ENDS : PhaseStatus.PHASE_ENDS);
    }
}
