package sk.uniba.fmph.dcs.power_grid;

import java.util.List;

/**
 * Runs one bureaucracy turn per player in player order and updates markets when the phase ends.
 */
public interface BureaucracyPhase {

    /**
     * Starts a bureaucracy round with the first player in the supplied order.
     *
     * @param playerOrder all participating players from first to last
     * @throws IllegalArgumentException if the order is empty or omits, adds, or repeats a player
     * @throws NullPointerException if the order or any player in it is null
     * @throws IllegalStateException if the current phase still has turns remaining
     */
    void startPhase(List<PlayerColor> playerOrder);

    /**
     * Runs the chosen power plants for the current player, or powers zero cities when the lists are empty.
     * A rejected request leaves the turn open for a retry.
     *
     * @param player the player taking the turn
     * @param powerPlantNumbers the power plants to operate
     * @param resourcesToBurn the fuel units to burn
     * @return the phase status on success, or an error if the request is rejected
     */
    Result<PhaseStatus> usePowerPlants(PlayerColor player, List<PowerPlantNumber> powerPlantNumbers,
            List<Resource> resourcesToBurn);

    /**
     * Updates the power plant market after the final player finishes.
     */
    void updatePowerPlantMarket();

    /**
     * Refills the resource market after the controller has checked for step transitions.
     */
    void refillResourceMarket();

    /**
     * Serializes the phase, current player, and remaining players in turn order.
     *
     * @return a JSON snapshot of the bureaucracy phase state
     */
    String getState();
}
