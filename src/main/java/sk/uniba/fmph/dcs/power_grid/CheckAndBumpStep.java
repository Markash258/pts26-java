package sk.uniba.fmph.dcs.power_grid;

import java.util.Objects;

/** Applies the Recharged step transitions at the phase boundaries chosen by the controller. */
public final class CheckAndBumpStep {

    private static final int FIRST_STEP = 1;
    private static final int SECOND_STEP = 2;
    private static final int THIRD_STEP = 3;
    private static final int MIN_PLAYERS = 2;
    private static final int MAX_PLAYERS = 6;
    private static final int STEP_TWO_HOUSES = 7;
    private static final int STEP_TWO_HOUSES_FOR_SIX_PLAYERS = 6;

    private final InterfaceTowns towns;
    private final ResourceMarket resourceMarket;
    private final InterfacePowerPlantMarketSteps powerPlantMarket;
    private final int stepTwoHouseCount;
    private int step = FIRST_STEP;

    /**
     * Creates the step coordinator for a new game with all collaborators in Step 1.
     *
     * @param towns the towns used for house counts and occupancy changes
     * @param resourceMarket the market that applies the resource refill rates
     * @param powerPlantMarket the market that tracks the Step 3 card and updates its layout
     * @param playerCount the number of competing players
     * @throws IllegalArgumentException if the player count is outside the supported range
     */
    public CheckAndBumpStep(final InterfaceTowns towns, final ResourceMarket resourceMarket,
            final InterfacePowerPlantMarketSteps powerPlantMarket, final int playerCount) {
        if (playerCount < MIN_PLAYERS || playerCount > MAX_PLAYERS) {
            throw new IllegalArgumentException("The game must have between 2 and 6 players.");
        }
        this.towns = Objects.requireNonNull(towns, "towns");
        this.resourceMarket = Objects.requireNonNull(resourceMarket, "resourceMarket");
        this.powerPlantMarket = Objects.requireNonNull(powerPlantMarket, "powerPlantMarket");
        stepTwoHouseCount = playerCount == MAX_PLAYERS ? STEP_TWO_HOUSES_FOR_SIX_PLAYERS : STEP_TWO_HOUSES;
    }

    /**
     * Returns the current game step.
     *
     * @return the step number from 1 to 3
     */
    public synchronized int getStep() {
        return step;
    }

    /**
     * Checks the house threshold after a building phase that continues to Bureaucracy.
     * A Step 3 card drawn by this transition takes effect at the next round boundary.
     * If Bureaucracy draws the card while still in Step 1, call this before refilling
     * resources so that refill uses the Step 2 rates.
     */
    public synchronized void checkAndBumpToStep2() {
        if (step == FIRST_STEP
                && (towns.getMaxNumberOfHouses() >= stepTwoHouseCount || powerPlantMarket.isStep3Start())) {
            startStep2();
        }
    }

    /**
     * Checks for a pending Step 3 before Buy Resources or before the next round.
     * The controller calls this after the corresponding Auction or Bureaucracy phase ends.
     */
    public synchronized void checkAndBumpToStep3() {
        if (step == THIRD_STEP || !powerPlantMarket.isStep3Start()) {
            return;
        }
        if (step == FIRST_STEP) {
            startStep2();
        }
        startStep3();
    }

    private void startStep2() {
        powerPlantMarket.startStep2();
        towns.startStep2();
        resourceMarket.startStep2();
        step = SECOND_STEP;
    }

    private void startStep3() {
        powerPlantMarket.startStep3();
        towns.startStep3();
        resourceMarket.startStep3();
        step = THIRD_STEP;
    }
}
