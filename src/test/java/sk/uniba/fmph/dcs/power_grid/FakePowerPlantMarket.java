package sk.uniba.fmph.dcs.power_grid;

/**
 * Fake test double for PowerPlantMarketAccess with no real market logic.
 * It only counts prepareNextTurn calls so Bureaucracy can be tested in isolation.
 */
final class FakePowerPlantMarket implements PowerPlantMarketAccess {
    int prepareNextTurnCalls;

    @Override
    public void prepareNextTurn() {
        prepareNextTurnCalls++;
    }
}
