package sk.uniba.fmph.dcs.power_grid;

import java.util.List;

/** Runs one resource-buying turn per player in reverse round order. */
public interface ResourceBuyingPhase {

    /**
     * Starts a round of purchases with the last player in the supplied order.
     * @param playerOrder all participating players from first to last
     * @throws IllegalArgumentException if the order is empty or omits, adds, or repeats a player
     * @throws NullPointerException if the order or any player in it is null
     * @throws IllegalStateException if the current phase still has turns remaining
     */
    void startPhase(List<PlayerColor> playerOrder);

    /**
     * Buys the requested fuel or passes. A rejected request leaves the turn open for a retry.
     * @param player the player taking the turn
     * @param requestedResources one entry per fuel unit, or an empty list to pass
     * @return the phase status on success, or an error for an inactive phase, a wrong player,
     *         a null list or entry, or a purchase rejected by the player's board
     */
    Result<PhaseStatus> buyResources(PlayerColor player, List<Resource> requestedResources);

    /**
     * Serializes the phase, current player, and remaining players in buying order.
     * @return a JSON snapshot with a null current player and empty queue when the phase is inactive
     */
    String getState();
}
