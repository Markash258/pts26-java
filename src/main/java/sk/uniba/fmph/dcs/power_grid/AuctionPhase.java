package sk.uniba.fmph.dcs.power_grid;

import java.util.List;

/**
 * Runs power plant auctions and any plant replacements they require.
 * Reject invalid requests before changing the auction or consuming the turn.
 * Report {@link PhaseStatus#PHASE_ENDS} after all auctions and required plant replacements finish.
 */
public interface AuctionPhase {

    /**
     * Starts an auction phase in round order.
     *
     * @param playerOrder all participating players from first to last
     * @param firstRound whether all players must buy a power plant this round
     */
    void startPhase(List<PlayerColor> playerOrder, boolean firstRound);

    Result<PhaseStatus> selectPowerPlantToBid(PlayerColor player, PowerPlantNumber powerPlantNumber, int firstBid);

    Result<PhaseStatus> doNotWantPowerPlant(PlayerColor player);

    Result<PhaseStatus> bidForCurrentPowerPlant(PlayerColor player, int bid);

    Result<PhaseStatus> doNotBidForCurrentPowerPlant(PlayerColor player);

    Result<PhaseStatus> removePowerPlant(PlayerColor player, PowerPlantNumber powerPlantNumber,
            List<Resource> removedResources);

    /**
     * Serializes the active auction, including any pending plant replacements.
     *
     * @return the phase state as a JSON object
     */
    String getState();
}
