package sk.uniba.fmph.dcs.power_grid;

/** Power plant market operations used when the game changes steps. */
public interface InterfacePowerPlantMarketSteps {

    /**
     * Permanently removes the lowest-numbered plant in the current market.
     * Draws one replacement if available.
     * A Step 3 card drawn at the start of Bureaucracy schedules Step 3 for the next round.
     */
    void startStep2();

    /**
     * Checks whether the Step 3 card has been drawn and the transition is pending.
     *
     * @return true after the card has been drawn until the market starts Step 3
     */
    boolean isStep3Start();

    /**
     * Applies the single-market layout for Step 3.
     * After an Auction draw, remove the marker from the future market and discard the lowest
     * plant in the current market. After a Bureaucracy draw, use the cards remaining after
     * those two removals have already taken place. The removals do not draw replacements.
     */
    void startStep3();
}
