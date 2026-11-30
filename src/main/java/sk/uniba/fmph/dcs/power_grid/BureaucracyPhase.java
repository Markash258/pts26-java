package sk.uniba.fmph.dcs.power_grid;

import java.util.List;

/**
 * Runs plant operation, payouts, and market maintenance at the end of a round.
 * Reject invalid requests before consuming fuel, paying players, or advancing the turn.
 */
public interface BureaucracyPhase {

    void startPhase(List<PlayerColor> playerOrder);

    /**
     * Runs a player's plants and pays for the towns powered on success.
     *
     * @param player the player operating plants
     * @param powerPlantNumbers the chosen plants
     * @param resourcesToBurn the fuel to consume
     * @return the phase status, ending the phase once all players finish, or a rejection reason
     */
    Result<PhaseStatus> usePowerPlants(PlayerColor player, List<PowerPlantNumber> powerPlantNumbers,
            List<Resource> resourcesToBurn);

    /** Updates the plant market after the final player. A draw can schedule Step 3. */
    void updatePowerPlantMarket();

    /** Refills the resource market after the controller has checked for Step 2. */
    void refillResourceMarket();

    /**
     * Serializes the currently active phase.
     *
     * @return the phase state as a JSON object
     */
    String getState();
}
