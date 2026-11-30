package sk.uniba.fmph.dcs.power_grid;

/**
 * Power plant market operations used by the bureaucracy phase.
 * PowerPlantMarket is an individual (red) class, so its implementation needs to be completed individually.
 */
public interface PowerPlantMarketAccess {

    /**
     * Updates the power plant market at the end of a turn.
     * Needs to be implemented individually as part of PowerPlantMarket.
     */
    void prepareNextTurn();
}
